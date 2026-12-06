package DuelCode_Backend.service;

import DuelCode_Backend.dto.ProblemRequest;
import DuelCode_Backend.exception.ResourceNotFoundException;
import DuelCode_Backend.Enum.Difficulty;
import DuelCode_Backend.model.Problem;
import DuelCode_Backend.model.User;
import DuelCode_Backend.repository.ProblemRepository;
import DuelCode_Backend.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProblemServiceTest {

    @Mock ProblemRepository problemRepository;
    @Mock UserRepository userRepository;
    @Mock DuelCode_Backend.repository.ModuleRepository moduleRepository;

    private ProblemService service() { return new ProblemService(problemRepository, userRepository, moduleRepository); }

    private Problem problem(long id, String title, Difficulty d) {
        return Problem.builder().id(id).title(title).description("d").difficulty(d).build();
    }

    @Test
    void getProblemsWithPagination() {
        when(problemRepository.findAll(any(PageRequest.class)))
            .thenReturn(new PageImpl<>(List.of(problem(1, "A", Difficulty.EASY))));
        var page = service().getProblems(PageRequest.of(0, 20), null, null);
        assertEquals(1, page.getTotalElements());
    }

    @Test
    void filterByDifficulty() {
        when(problemRepository.findByDifficulty(eq(Difficulty.HARD), any()))
            .thenReturn(new PageImpl<>(List.of(problem(1, "X", Difficulty.HARD))));
        var page = service().getProblems(PageRequest.of(0, 20), Difficulty.HARD, null);
        assertEquals(Difficulty.HARD, page.getContent().get(0).getDifficulty());
    }

    @Test
    void searchByTitle() {
        when(problemRepository.findByTitleContainingIgnoreCase(eq("two"), any()))
            .thenReturn(new PageImpl<>(List.of(problem(1, "Two Sum", Difficulty.EASY))));
        var page = service().getProblems(PageRequest.of(0, 20), null, "two");
        assertEquals("Two Sum", page.getContent().get(0).getTitle());
    }

    @Test
    void filterByDifficultyAndTitle() {
        when(problemRepository.findByDifficultyAndTitleContainingIgnoreCase(eq(Difficulty.EASY), eq("sum"), any()))
            .thenReturn(new PageImpl<>(List.of(problem(1, "Two Sum", Difficulty.EASY))));
        var page = service().getProblems(PageRequest.of(0, 20), Difficulty.EASY, "sum");
        assertEquals(1, page.getTotalElements());
    }

    @Test
    void getProblemNotFound() {
        when(problemRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service().getProblem(99L));
    }

    @Test
    void createProblem() {
        User admin = User.builder().id(1L).email("a@e.com").username("a").build();
        when(userRepository.findByEmail("a@e.com")).thenReturn(Optional.of(admin));
        when(problemRepository.save(any())).thenAnswer(i -> {
            Problem p = i.getArgument(0); p.setId(100L); return p;
        });
        var req = ProblemRequest.builder().title("T").description("D").difficulty(Difficulty.MEDIUM)
            .supportedLanguages(List.of("JAVA", "PYTHON")).timeLimit(2).memoryLimit(256).build();
        var dto = service().createProblem(req, "a@e.com");
        assertEquals(100L, dto.getId());
        assertEquals(List.of("JAVA", "PYTHON"), dto.getSupportedLanguages());
        assertEquals(1L, dto.getCreatedById());
    }

    @Test
    void updateProblem() {
        Problem p = problem(1, "old", Difficulty.EASY);
        when(problemRepository.findById(1L)).thenReturn(Optional.of(p));
        when(problemRepository.save(any())).thenAnswer(i -> i.getArgument(0));
        var req = ProblemRequest.builder().title("new").description("d").difficulty(Difficulty.HARD).build();
        var dto = service().updateProblem(1L, req);
        assertEquals("new", dto.getTitle());
        assertEquals(Difficulty.HARD, dto.getDifficulty());
    }

    @Test
    void deleteProblem() {
        when(problemRepository.existsById(1L)).thenReturn(true);
        service().deleteProblem(1L);
        verify(problemRepository).deleteById(1L);
    }

    @Test
    void deleteProblemNotFound() {
        when(problemRepository.existsById(1L)).thenReturn(false);
        assertThrows(ResourceNotFoundException.class, () -> service().deleteProblem(1L));
    }
}
