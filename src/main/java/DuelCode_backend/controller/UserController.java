package DuelCode_backend.controller;

import DuelCode_backend.common.ApiResponse;
import DuelCode_backend.dto.PageResponse;
import DuelCode_backend.dto.UserDTO;
import DuelCode_backend.dto.UserUpdateDTO;
import DuelCode_backend.exception.ResourceNotFoundException;
import DuelCode_backend.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;

@RequestMapping("/api/users")
@RestController
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;
    private final DuelCode_backend.service.UserPreferenceService userPreferenceService;
    private final DuelCode_backend.repository.UserRepository userRepository;
    private final DuelCode_backend.service.ProfileImageService profileImageService;

    @GetMapping("/me")
    public ApiResponse<UserDTO> me(Authentication authentication) {
        return ApiResponse.success(userService.getCurrentUser(authentication.getName()));
    }

    @PutMapping("/me")
    public ApiResponse<UserDTO> updateMe(Authentication authentication, @Valid @RequestBody UserUpdateDTO dto) {
        return ApiResponse.success(userService.updateProfile(authentication.getName(), dto));
    }

    @PostMapping(value = "/me/avatar", consumes = org.springframework.http.MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<UserDTO> uploadAvatar(Authentication authentication,
                                             @RequestParam("file") org.springframework.web.multipart.MultipartFile file) {
        return ApiResponse.success(HttpStatus.OK.value(),
            profileImageService.updateAvatar(authentication.getName(), file),
            "Profile image updated");
    }

    @DeleteMapping("/me/avatar")
    public ApiResponse<UserDTO> removeAvatar(Authentication authentication) {
        return ApiResponse.success(HttpStatus.OK.value(),
            profileImageService.removeAvatar(authentication.getName()),
            "Profile image removed");
    }

    @GetMapping("/me/preferences")
    public ApiResponse<DuelCode_backend.model.UserPreference> getPreferences(Authentication authentication) {
        Long userId = resolveUserId(authentication);
        return ApiResponse.success(userPreferenceService.getOrCreate(userId));
    }

    @PutMapping("/me/preferences")
    public ApiResponse<DuelCode_backend.model.UserPreference> updatePreferences(Authentication authentication,
                                                                                @RequestBody DuelCode_backend.service.UserPreferenceService.UserPreferencePatch patch) {
        Long userId = resolveUserId(authentication);
        return ApiResponse.success(userPreferenceService.update(userId, patch));
    }

    private Long resolveUserId(Authentication authentication) {
        return userRepository.findByEmail(authentication.getName())
            .orElseThrow(() -> new ResourceNotFoundException("User not found"))
            .getId();
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<PageResponse<UserDTO>> listAll(Pageable pageable) {
        return ApiResponse.success(PageResponse.from(userService.getAllUsers(pageable)));
    }

    /**
     * View a user profile. Only the owner or an ADMIN may read it; other
     * authenticated users get 403 (private profile information is protected).
     */
    @GetMapping("/{id}")
    public ApiResponse<UserDTO> getById(@PathVariable Long id, Authentication authentication) {
        Long requesterId = resolveUserId(authentication);
        boolean isAdmin = authentication.getAuthorities().stream()
            .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
        if (!isAdmin && !requesterId.equals(id)) {
            throw new AccessDeniedException("Cannot view another user's profile");
        }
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
