package DuelCode_backend.service;

import DuelCode_backend.exception.ResourceNotFoundException;
import DuelCode_backend.model.User;
import DuelCode_backend.repository.UserRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Controlled, transactional account-deletion workflow.
 *
 * <p>Strategy:
 * <ul>
 *   <li>Restrictive foreign keys stay in place (no DB-level ON DELETE CASCADE).</li>
 *   <li>Shared content (problems, contests) is never deleted: the deleted user's
 *       ownership reference is detached ({@code created_by = NULL}) so other
 *       users keep access to shared records.</li>
 *   <li>Challenge invitations are removed from both sides (inviter and invitee).</li>
 *   <li>Personal records are deleted child-first in FK-safe order, always scoped
 *       to the target user id; no query can touch another user's records.</li>
 *   <li>The user row is deleted last.</li>
 * </ul>
 * This service is intentionally not exposed as an endpoint yet; Profile Settings
 * can call it later after its own confirmation step.
 */
@Service
@RequiredArgsConstructor
public class AccountDeletionService {

    private final UserRepository userRepository;

    @PersistenceContext
    private EntityManager entityManager;

    /** Counts what a deletion would affect, without changing data. */
    @Transactional(readOnly = true)
    public Map<String, Long> previewUserDependencies(Long userId) {
        requireUser(userId);
        Map<String, Long> counts = new LinkedHashMap<>();
        count(counts, userId, "problemsOwnedDetached",
            "SELECT COUNT(*) FROM problems WHERE created_by = :uid");
        count(counts, userId, "contestsOwnedDetached",
            "SELECT COUNT(*) FROM contests WHERE created_by = :uid");
        count(counts, userId, "challengeInvitations",
            "SELECT COUNT(*) FROM challenge_invitations WHERE inviter_id = :uid OR invitee_id = :uid");
        count(counts, userId, "contestParticipants",
            "SELECT COUNT(*) FROM contest_participants WHERE user_id = :uid");
        count(counts, userId, "submissionResults",
            "SELECT COUNT(*) FROM submission_results WHERE submission_id IN (SELECT id FROM submissions WHERE user_id = :uid)");
        count(counts, userId, "submissions",
            "SELECT COUNT(*) FROM submissions WHERE user_id = :uid");
        count(counts, userId, "levelEvaluations",
            "SELECT COUNT(*) FROM level_evaluations WHERE user_id = :uid OR submission_id IN (SELECT id FROM submissions WHERE user_id = :uid)");
        count(counts, userId, "learningAttempts",
            "SELECT COUNT(*) FROM learning_attempts WHERE user_id = :uid");
        count(counts, userId, "questionRecommendations",
            "SELECT COUNT(*) FROM question_recommendations WHERE user_id = :uid");
        count(counts, userId, "learningSessions",
            "SELECT COUNT(*) FROM learning_sessions WHERE user_id = :uid");
        count(counts, userId, "codingSessions",
            "SELECT COUNT(*) FROM coding_sessions WHERE user_id = :uid");
        count(counts, userId, "aiQuestionGenerations",
            "SELECT COUNT(*) FROM ai_question_generations WHERE user_id = :uid");
        count(counts, userId, "topicSkills",
            "SELECT COUNT(*) FROM topic_skills WHERE user_id = :uid");
        count(counts, userId, "userLevels",
            "SELECT COUNT(*) FROM user_levels WHERE user_id = :uid");
        count(counts, userId, "userSkillProfiles",
            "SELECT COUNT(*) FROM user_skill_profiles WHERE user_id = :uid");
        count(counts, userId, "userPreferences",
            "SELECT COUNT(*) FROM user_preferences WHERE user_id = :uid");
        count(counts, userId, "userRoles",
            "SELECT COUNT(*) FROM user_roles WHERE user_id = :uid");
        return counts;
    }

    /**
     * Deletes one user account and the user's eligible personal records in a
     * single transaction. Shared problems and contests are retained.
     */
    @Transactional
    public DeletionResult deleteUserAccount(Long userId) {
        User user = requireUser(userId);
        String email = user.getEmail() == null ? "" : user.getEmail().trim().toLowerCase(Locale.ROOT);
        Map<String, Long> deleted = new LinkedHashMap<>();

        // Shared content is preserved; ownership is only detached.
        int problemsDetached = execute(
            "UPDATE problems SET created_by = NULL WHERE created_by = :uid", userId);
        int contestsDetached = execute(
            "UPDATE contests SET created_by = NULL WHERE created_by = :uid", userId);
        record(deleted, "problemsOwnedDetached", problemsDetached);
        record(deleted, "contestsOwnedDetached", contestsDetached);

        // Personal records, child-first to satisfy restrictive foreign keys.
        record(deleted, "challengeInvitations", execute(
            "DELETE FROM challenge_invitations WHERE inviter_id = :uid OR invitee_id = :uid", userId));
        record(deleted, "contestParticipants", execute(
            "DELETE FROM contest_participants WHERE user_id = :uid", userId));
        record(deleted, "submissionResults", execute(
            "DELETE FROM submission_results WHERE submission_id IN (SELECT id FROM submissions WHERE user_id = :uid)", userId));
        record(deleted, "levelEvaluations", execute(
            "DELETE FROM level_evaluations WHERE user_id = :uid OR submission_id IN (SELECT id FROM submissions WHERE user_id = :uid)", userId));
        record(deleted, "learningAttempts", execute(
            "DELETE FROM learning_attempts WHERE user_id = :uid", userId));
        record(deleted, "questionRecommendations", execute(
            "DELETE FROM question_recommendations WHERE user_id = :uid", userId));
        record(deleted, "learningSessions", execute(
            "DELETE FROM learning_sessions WHERE user_id = :uid", userId));
        record(deleted, "submissions", execute(
            "DELETE FROM submissions WHERE user_id = :uid", userId));
        record(deleted, "codingSessions", execute(
            "DELETE FROM coding_sessions WHERE user_id = :uid", userId));
        record(deleted, "aiQuestionGenerations", execute(
            "DELETE FROM ai_question_generations WHERE user_id = :uid", userId));
        record(deleted, "topicSkills", execute(
            "DELETE FROM topic_skills WHERE user_id = :uid", userId));
        record(deleted, "userLevels", execute(
            "DELETE FROM user_levels WHERE user_id = :uid", userId));
        record(deleted, "userSkillProfiles", execute(
            "DELETE FROM user_skill_profiles WHERE user_id = :uid", userId));
        record(deleted, "userPreferences", execute(
            "DELETE FROM user_preferences WHERE user_id = :uid", userId));

        // OTP records and audit trail for this account only.
        record(deleted, "otpAudit", execute(
            "DELETE FROM otp_verification WHERE LOWER(email) = :email OR otp_id IN "
                + "(SELECT id FROM email_verification WHERE user_id = :uid OR LOWER(email) = :email)",
            userId, email));
        record(deleted, "emailVerification", execute(
            "DELETE FROM email_verification WHERE user_id = :uid OR LOWER(email) = :email",
            userId, email));
        record(deleted, "userRoles", execute(
            "DELETE FROM user_roles WHERE user_id = :uid", userId));
        int users = execute("DELETE FROM users WHERE id = :uid", userId);
        record(deleted, "user", users);

        entityManager.flush();
        entityManager.clear();
        return new DeletionResult(userId, email, users == 1, deleted);
    }

    private User requireUser(Long userId) {
        if (userId == null) {
            throw new IllegalArgumentException("User id is required for account deletion");
        }
        return userRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));
    }

    private void count(Map<String, Long> counts, Long userId, String key, String sql) {
        Number n = (Number) entityManager.createNativeQuery(sql)
            .setParameter("uid", userId)
            .getSingleResult();
        long value = n == null ? 0L : n.longValue();
        counts.put(key, value);
    }

    private int execute(String sql, Long userId) {
        Query query = entityManager.createNativeQuery(sql).setParameter("uid", userId);
        return query.executeUpdate();
    }

    private int execute(String sql, Long userId, String email) {
        Query query = entityManager.createNativeQuery(sql)
            .setParameter("uid", userId)
            .setParameter("email", email);
        return query.executeUpdate();
    }

    private void record(Map<String, Long> deleted, String key, int count) {
        if (count > 0) deleted.put(key, (long) count);
    }

    /** Result of a controlled account deletion. */
    public record DeletionResult(Long userId, String email, boolean userDeleted, Map<String, Long> deletedRecords) {
    }
}
