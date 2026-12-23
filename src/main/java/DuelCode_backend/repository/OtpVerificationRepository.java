package DuelCode_backend.repository;

import DuelCode_backend.model.OtpVerification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface OtpVerificationRepository extends JpaRepository<OtpVerification, Long> {

    List<OtpVerification> findByEmailOrderByAttemptedAtDesc(String email);

    List<OtpVerification> findByOtpIdOrderByAttemptedAtDesc(Long otpId);

    long countByOtpIdAndStatus(Long otpId, OtpVerification.Status status);
}
