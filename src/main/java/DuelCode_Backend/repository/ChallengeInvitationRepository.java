package DuelCode_Backend.repository;

import DuelCode_Backend.model.ChallengeInvitation;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ChallengeInvitationRepository extends JpaRepository<ChallengeInvitation, Long> {
    Page<ChallengeInvitation> findByInviteeId(Long inviteeId, Pageable pageable);
    Page<ChallengeInvitation> findByInviterId(Long inviterId, Pageable pageable);
    Page<ChallengeInvitation> findByInviteeIdAndStatus(Long inviteeId, ChallengeInvitation.Status status, Pageable pageable);
}
