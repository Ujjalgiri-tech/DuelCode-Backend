package DuelCode_Backend.service;

import DuelCode_Backend.dto.UserDTO;
import DuelCode_Backend.dto.UserUpdateDTO;
import DuelCode_Backend.exception.InvalidRequestException;
import DuelCode_Backend.exception.ResourceNotFoundException;
import DuelCode_Backend.Enum.AccountStatus;
import DuelCode_Backend.model.User;
import DuelCode_Backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserService {

    private final UserRepository userRepository;

    public UserDTO getCurrentUser(String email) {
        User user = userRepository.findByEmailWithRoles(email)
            .orElseThrow(() -> new ResourceNotFoundException("User not found with email: " + email));
        return UserDTO.from(user);
    }

    public UserDTO getCurrentUserById(Long id) {
        return getUserById(id);
    }

    public UserDTO getUserById(Long id) {
        User user = userRepository.findByIdWithRoles(id)
            .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
        return UserDTO.from(user);
    }

    @Transactional
    public UserDTO updateProfile(String email, UserUpdateDTO dto) {
        User user = userRepository.findByEmailWithRoles(email)
            .orElseThrow(() -> new ResourceNotFoundException("User not found with email: " + email));

        if (dto.getUsername() != null && !dto.getUsername().isBlank()) {
            String newUsername = dto.getUsername().trim();
            if (!newUsername.equals(user.getUsername()) && userRepository.existsByUsername(newUsername)) {
                throw new InvalidRequestException("Username already taken: " + newUsername);
            }
            user.setUsername(newUsername);
        }
        if (dto.getFullName() != null) {
            user.setFullName(dto.getFullName());
        }
        if (dto.getProfilePicture() != null) {
            user.setProfilePicture(dto.getProfilePicture());
        }
        // role, accountStatus, email, googleId are never updatable by the user.
        return UserDTO.from(userRepository.save(user));
    }

    public List<UserDTO> getAllUsers() {
        return UserDTO.from(userRepository.findAllWithRoles());
    }

    public Page<UserDTO> getAllUsers(Pageable pageable) {
        return userRepository.findAllWithRoles(pageable).map(UserDTO::from);
    }

    @Transactional
    public UserDTO deactivateUser(Long id) {
        User user = userRepository.findByIdWithRoles(id)
            .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
        user.setAccountStatus(AccountStatus.DEACTIVATED);
        return UserDTO.from(userRepository.save(user));
    }

    public boolean emailExists(String email) {
        return userRepository.existsByEmail(email);
    }
}
