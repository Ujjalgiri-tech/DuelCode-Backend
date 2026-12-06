package DuelCode_Backend.repository;

import DuelCode_Backend.model.Example;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ExampleRepository extends JpaRepository<Example, Long> {
    List<Example> findByProblemIdOrderByOrdinalAsc(Long problemId);
}
