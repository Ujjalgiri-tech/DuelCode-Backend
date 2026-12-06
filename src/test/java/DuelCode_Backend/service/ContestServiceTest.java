package DuelCode_Backend.service;

import DuelCode_Backend.dto.ContestRequest;
import DuelCode_Backend.exception.ContestException;
import DuelCode_Backend.exception.ResourceNotFoundException;
import DuelCode_Backend.model.*;
import DuelCode_Backend.Enum.*;
import DuelCode_Backend.repository.ContestRepository;
import DuelCode_Backend.repository.ProblemRepository;
import DuelCode_Backend.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ContestServiceTest {

    @Mock ContestRepository contestRepository;
    @Mock ProblemRepository problemRepository;
    @Mock UserRepository userRepository;

    private ContestService service() { return new ContestService(contestRepository, problemRepository, userRepository); }

    private Contest contest(long id, LocalDateTime start, LocalDateTime end) {
        return Contest.builder().id(id).title("C").startTime(start).endTime(end)
            .status(ContestStatus.RUNNING).problems(new HashSet<>()).participants(new HashSet<>()).build();
    }

    @Test
    void createContest() {
        when(userRepository.findByEmail("a@e.com")).thenReturn(Optional.of(User.builder().id(1L).email("a@e.com").build()));
        when(problemRepository.findAllById(List.of(1L))).thenReturn(List.of(Problem.builder().id(1L).build()));
        when(contestRepository.save(any())).thenAnswer(i -> i.getArgument(0));
        LocalDateTime start = LocalDateTime.now().plusHours(1);
        var dto = service().createContest(ContestRequest.builder().title("T").startTime(start).endTime(start.plusHours(2))
            .problemIds(List.of(1L)).build(), "a@e.com");
        assertEquals(1, dto.getProblemIds().size());
        assertEquals(ContestStatus.UPCOMING, dto.getStatus());
    }

    @Test
    void rejectsInvalidTimes() {
        LocalDateTime t = LocalDateTime.now();
        assertThrows(ContestException.class, () -> service().createContest(
            ContestRequest.builder().title("T").startTime(t).endTime(t).build(), "a@e.com"));
    }

    @Test
    void getContestNotFound() {
        when(contestRepository.findById(1L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service().getContest(1L));
    }

    @Test
    void registerAddsParticipantIdempotent() {
        Contest c = contest(1, LocalDateTime.now().minusHours(1), LocalDateTime.now().plusHours(1));
        User u = User.builder().id(9L).email("u@e.com").username("u").build();
        when(contestRepository.findById(1L)).thenReturn(Optional.of(c));
        when(userRepository.findByEmail("u@e.com")).thenReturn(Optional.of(u));
        when(contestRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        service().register(1L, "u@e.com");
        service().register(1L, "u@e.com"); // idempotent
        assertEquals(1, c.getParticipants().size());
    }

    @Test
    void registerRejectedWhenEnded() {
        Contest c = contest(1, LocalDateTime.now().minusHours(3), LocalDateTime.now().minusHours(1));
        when(contestRepository.findById(1L)).thenReturn(Optional.of(c));
        when(userRepository.findByEmail("u@e.com")).thenReturn(Optional.of(User.builder().id(9L).email("u@e.com").build()));
        assertThrows(ContestException.class, () -> service().register(1L, "u@e.com"));
    }

    @Test
    void updateContest() {
        Contest c = contest(1, LocalDateTime.now().plusHours(1), LocalDateTime.now().plusHours(2));
        when(contestRepository.findById(1L)).thenReturn(Optional.of(c));
        when(contestRepository.save(any())).thenAnswer(i -> i.getArgument(0));
        LocalDateTime s = LocalDateTime.now().plusDays(1);
        var dto = service().updateContest(1L, ContestRequest.builder().title("New").startTime(s).endTime(s.plusHours(2)).build());
        assertEquals("New", dto.getTitle());
    }

    @Test
    void isRegistered() {
        Contest c = contest(1, LocalDateTime.now(), LocalDateTime.now().plusHours(1));
        c.getParticipants().add(User.builder().id(9L).build());
        when(contestRepository.findById(1L)).thenReturn(Optional.of(c));
        assertTrue(service().isRegistered(1L, 9L));
        assertFalse(service().isRegistered(1L, 10L));
    }
}
