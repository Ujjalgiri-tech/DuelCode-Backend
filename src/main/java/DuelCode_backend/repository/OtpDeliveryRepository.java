package DuelCode_backend.repository;

import DuelCode_backend.model.OtpDelivery;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface OtpDeliveryRepository extends JpaRepository<OtpDelivery, Long> {
    Optional<OtpDelivery> findByRequestId(String requestId);
}
