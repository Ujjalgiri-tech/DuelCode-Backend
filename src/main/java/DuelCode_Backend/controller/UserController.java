package DuelCode_Backend.controller;

import DuelCode_Backend.common.ApiResponse;
import DuelCode_Backend.dto.UserDTO;
import DuelCode_Backend.dto.UserUpdateDTO;
import DuelCode_Backend.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RequestMapping("/api/users")
@RestController
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;
    private final DuelCode_Backend.service.UserPreferenceService userPreferenceService;
    private final DuelCode_Backend.repository.UserRepository userRepository;

    @GetMapping("/me")
    public ApiResponse<UserDTO> me(Authentication authentication) {
        return ApiResponse.success(userService.getCurrentUser(authentication.getName()));
    }

    @PutMapping("/me")
    public ApiResponse<UserDTO> updateMe(Authentication authentication, @Valid @RequestBody UserUpdateDTO dto) {
        return ApiResponse.success(userService.updateProfile(authentication.getName(), dto));
    }

    @GetMapping("/me/preferences")
    public ApiResponse<DuelCode_Backend.model.UserPreference> getPreferences(Authentication authentication) {
        Long userId = resolveUserId(authentication);
        return ApiResponse.success(userPreferenceService.getOrCreate(userId));
    }

    @PutMapping("/me/preferences")
    public ApiResponse<DuelCode_Backend.model.UserPreference> updatePreferences(Authentication authentication,
            @RequestBody DuelCode_Backend.service.UserPreferenceService.UserPreferencePatch patch) {
        Long userId = resolveUserId(authentication);
        return ApiResponse.success(userPreferenceService.update(userId, patch));
    }

    private Long resolveUserId(Authentication authentication) {
        return userRepository.findByEmail(authentication.getName())
            .orElseThrow(() -> new DuelCode_Backend.exception.ResourceNotFoundException("User not found"))
            .getId();
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<Page<UserDTO>> listAll(Pageable pageable) {
        return ApiResponse.success(userService.getAllUsers(pageable));
    }

    @GetMapping("/{id}")
    public ApiResponse<UserDTO> getById(@PathVariable Long id) {
        return ApiResponse.success(userService.getUserById(id));
    }

    @GetMapping("/exists")
    public ApiResponse<Boolean> emailExists(@RequestParam String email) {
        return ApiResponse.success(userService.emailExists(email));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<UserDTO> deactivate(@PathVariable Long id) {
        return ApiResponse.success(userService.deactivateUser(id));
    }
}
