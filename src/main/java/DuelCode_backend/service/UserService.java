package DuelCode_backend.service;

import DuelCode_backend.dto.UserDTO;
import DuelCode_backend.dto.UserUpdateDTO;
import DuelCode_backend.exception.InvalidRequestException;
import DuelCode_backend.exception.ResourceNotFoundException;
import DuelCode_backend.Enum.AccountStatus;
import DuelCode_backend.model.User;
import DuelCode_backend.repository.UserRepository;
import DuelCode_backend.validation.UsernamePolicy;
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

        if (dto.getUsername() != null) {
            String newUsername = dto.getUsername().trim();
            if (!UsernamePolicy.isValidUsername(newUsername)) {
                throw new InvalidRequestException(UsernamePolicy.USERNAME_MESSAGE);
            }
            if (!newUsername.equalsIgnoreCase(user.getUsername())
                    && userRepository.existsByUsernameIgnoreCase(newUsername)) {
                throw new InvalidRequestException("Username already taken: " + newUsername);
            }
            user.setUsername(newUsername);
        }
        if (dto.getFullName() != null) {
            String fullName = dto.getFullName().trim();
            if (fullName.isEmpty()) {
                throw new InvalidRequestException("Full name cannot be empty");
            }
            if (!UsernamePolicy.isValidFullName(fullName)) {
                throw new InvalidRequestException(UsernamePolicy.FULL_NAME_MESSAGE);
            }
            user.setFullName(fullName);
        }
        if (dto.getPhone() != null) {
            String phone = dto.getPhone().trim();
            user.setPhone(phone.isEmpty() ? null : phone);
        }
        if (dto.getAddress() != null) {
            String address = dto.getAddress().trim();
            user.setAddress(address.isEmpty() ? null : address);
        }
        if (dto.getProfilePicture() != null) {
            String picture = dto.getProfilePicture().trim();
            user.setProfilePicture(picture.isEmpty() ? null : picture);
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
