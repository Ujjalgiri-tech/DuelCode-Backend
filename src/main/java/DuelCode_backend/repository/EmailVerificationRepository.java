package DuelCode_backend.repository;

import DuelCode_backend.model.EmailVerification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface EmailVerificationRepository extends JpaRepository<EmailVerification, Long> {

    Optional<EmailVerification> findByEmailAndPurpose(String email, EmailVerification.Purpose purpose);

    Optional<EmailVerification> findTopByEmailAndPurposeOrderByCreatedAtDesc(String email, EmailVerification.Purpose purpose);

    List<EmailVerification> findByEmailAndPurposeOrderByCreatedAtDesc(String email, EmailVerification.Purpose purpose);

    List<EmailVerification> findByEmailAndPurposeAndConsumedAtIsNull(String email, EmailVerification.Purpose purpose);

    @Query("SELECT ev FROM EmailVerification ev WHERE ev.email = :email AND ev.purpose = :purpose AND ev.consumedAt IS NULL AND ev.expiresAt > :now")
    Optional<EmailVerification> findActiveByEmailAndPurpose(
            @Param("email") String email,
            @Param("purpose") EmailVerification.Purpose purpose,
            @Param("now") LocalDateTime now);

    @Modifying
    @Query("DELETE FROM EmailVerification ev WHERE ev.email = :email AND ev.purpose = :purpose")
    int deleteByEmailAndPurpose(@Param("email") String email, @Param("purpose") EmailVerification.Purpose purpose);

    @Query("SELECT ev FROM EmailVerification ev WHERE ev.email = :email ORDER BY ev.createdAt DESC")
    List<EmailVerification> findByEmailOrderByCreatedAtDesc(@Param("email") String email);

    long countByEmailAndPurposeAndCreatedAtAfter(String email, EmailVerification.Purpose purpose, LocalDateTime after);

    long countByUserIdAndPurposeAndCreatedAtAfter(Long userId, EmailVerification.Purpose purpose, LocalDateTime after);

    @Query("SELECT COUNT(ev) FROM EmailVerification ev WHERE ev.userId = :userId AND ev.purpose = :purpose AND ev.createdAt > :after")
    long countRecentByUserAndPurpose(@Param("userId") Long userId,
                                     @Param("purpose") EmailVerification.Purpose purpose,
                                     @Param("after") LocalDateTime after);
}
