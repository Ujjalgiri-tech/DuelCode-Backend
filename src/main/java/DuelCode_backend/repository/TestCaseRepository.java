package DuelCode_backend.repository;

import DuelCode_backend.model.TestCase;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TestCaseRepository extends JpaRepository<TestCase, Long> {

    List<TestCase> findByProblemIdAndIsSampleTrue(Long problemId);

    List<TestCase> findByProblemId(Long problemId);

    List<TestCase> findByProblemIdOrderByIdAsc(Long problemId);

    void deleteByProblemId(Long problemId);
}
