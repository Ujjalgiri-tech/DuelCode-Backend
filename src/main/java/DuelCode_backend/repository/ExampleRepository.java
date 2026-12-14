package DuelCode_backend.repository;

import DuelCode_backend.model.Example;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ExampleRepository extends JpaRepository<Example, Long> {
    List<Example> findByProblemIdOrderByOrdinalAsc(Long problemId);
}
