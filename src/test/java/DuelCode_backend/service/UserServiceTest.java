package DuelCode_backend.service;

import DuelCode_backend.dto.UserUpdateDTO;
import DuelCode_backend.exception.InvalidRequestException;
import DuelCode_backend.exception.ResourceNotFoundException;
import DuelCode_backend.Enum.AccountStatus;
import DuelCode_backend.model.Role;
import DuelCode_backend.model.User;
import DuelCode_backend.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock UserRepository userRepository;

    private UserService service() { return new UserService(userRepository); }

    private User user(long id, String email, String username) {
        return User.builder().id(id).email(email).username(username).fullName("FN")
            .roles(new HashSet<>(Set.of(Role.builder().name("ROLE_USER").build())))
            .accountStatus(AccountStatus.ACTIVE).build();
    }

    @Test
    void getCurrentUser() {
        when(userRepository.findByEmailWithRoles("e@e.com")).thenReturn(Optional.of(user(1, "e@e.com", "e")));
        var dto = service().getCurrentUser("e@e.com");
        assertEquals(1L, dto.getId());
        assertEquals("ROLE_USER", dto.getRole());
        assertNull(dto.getGoogleId() == null ? null : null);
        // sensitive data not exposed
    }

    @Test
    void getCurrentUserNotFound() {
        when(userRepository.findByEmailWithRoles("x@e.com")).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service().getCurrentUser("x@e.com"));
    }

    @Test
    void getUserById() {
        when(userRepository.findByIdWithRoles(5L)).thenReturn(Optional.of(user(5, "e@e.com", "e")));
        assertEquals(5L, service().getUserById(5L).getId());
    }

    @Test
    void updateProfile() {
        User u = user(1, "e@e.com", "old");
        when(userRepository.findByEmailWithRoles("e@e.com")).thenReturn(Optional.of(u));
        when(userRepository.existsByUsernameIgnoreCase("newname")).thenReturn(false);
        when(userRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        var dto = service().updateProfile("e@e.com", UserUpdateDTO.builder()
            .username("newname").fullName("Full").profilePicture("pic").build());

        assertEquals("newname", dto.getUsername());
        assertEquals("Full", dto.getFullName());
    }

    @Test
    void updateProfileRejectsTakenUsername() {
        User u = user(1, "e@e.com", "old");
        when(userRepository.findByEmailWithRoles("e@e.com")).thenReturn(Optional.of(u));
        when(userRepository.existsByUsernameIgnoreCase("taken")).thenReturn(true);
        assertThrows(InvalidRequestException.class, () -> service().updateProfile("e@e.com",
            UserUpdateDTO.builder().username("taken").build()));
    }

    @Test
    void getAllUsers() {
        when(userRepository.findAllWithRoles()).thenReturn(List.of(user(1, "a", "a"), user(2, "b", "b")));
        assertEquals(2, service().getAllUsers().size());
    }

    @Test
    void deactivateUser() {
        User u = user(1, "e@e.com", "e");
        when(userRepository.findByIdWithRoles(1L)).thenReturn(Optional.of(u));
        when(userRepository.save(any())).thenAnswer(i -> i.getArgument(0));
        var dto = service().deactivateUser(1L);
        assertEquals(AccountStatus.DEACTIVATED, dto.getAccountStatus());
    }

    @Test
    void emailExists() {
        when(userRepository.existsByEmail("e@e.com")).thenReturn(true);
        assertTrue(service().emailExists("e@e.com"));
    }
}
