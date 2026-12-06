package DuelCode_Backend.service;

import DuelCode_Backend.model.UserPreference;
import DuelCode_Backend.repository.UserPreferenceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class UserPreferenceService {

    private final UserPreferenceRepository repository;

    @Transactional(readOnly = true)
    public UserPreference getOrCreate(Long userId) {
        return repository.findByUserId(userId).orElseGet(() -> {
            UserPreference pref = UserPreference.builder().userId(userId).build();
            return repository.save(pref);
        });
    }

    public UserPreference update(Long userId, UserPreferencePatch patch) {
        UserPreference pref = getOrCreate(userId);
        if (patch.defaultLanguage != null) pref.setDefaultLanguage(patch.defaultLanguage);
        if (patch.editorFontSize != null) pref.setEditorFontSize(patch.editorFontSize);
        if (patch.editorTheme != null) pref.setEditorTheme(patch.editorTheme);
        if (patch.theme != null) pref.setTheme(patch.theme);
        if (patch.emailNotifications != null) pref.setEmailNotifications(patch.emailNotifications);
        if (patch.challengeNotifications != null) pref.setChallengeNotifications(patch.challengeNotifications);
        if (patch.submissionNotifications != null) pref.setSubmissionNotifications(patch.submissionNotifications);
        if (patch.newsletter != null) pref.setNewsletter(patch.newsletter);
        if (patch.profileVisibility != null) pref.setProfileVisibility(patch.profileVisibility);
        return repository.save(pref);
    }

    public static class UserPreferencePatch {
        public String defaultLanguage;
        public Integer editorFontSize;
        public String editorTheme;
        public String theme;
        public Boolean emailNotifications;
        public Boolean challengeNotifications;
        public Boolean submissionNotifications;
        public Boolean newsletter;
        public String profileVisibility;
    }
}
