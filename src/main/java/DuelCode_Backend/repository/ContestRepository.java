package DuelCode_Backend.repository;

import DuelCode_Backend.model.Contest;
import DuelCode_Backend.Enum.ContestStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ContestRepository extends JpaRepository<Contest, Long> {

    Page<Contest> findByStatus(ContestStatus status, Pageable pageable);
}
