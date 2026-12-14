package DuelCode_backend.controller;

import DuelCode_backend.common.ApiResponse;
import DuelCode_backend.dto.UserDTO;
import DuelCode_backend.exception.ResourceNotFoundException;
import DuelCode_backend.model.User;
import DuelCode_backend.repository.UserRepository;
import DuelCode_backend.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RequestMapping("/api/auth")
@RestController
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final UserRepository userRepository;

    /** Logout / token invalidation. Revokes the presented JWT by blacklisting its JTI. */
    @PostMapping("/logout")
    public ApiResponse<Void> logout(HttpServletRequest request) {
        authService.logout(extractToken(request));
        return ApiResponse.success();
    }

    /** Register a new local user with email + password. Returns issued JWT. */
    @PostMapping("/register")
    @org.springframework.web.bind.annotation.ResponseStatus(org.springframework.http.HttpStatus.CREATED)
    public ApiResponse<DuelCode_backend.dto.AuthResponse> register(@jakarta.validation.Valid @org.springframework.web.bind.annotation.RequestBody DuelCode_backend.dto.RegisterRequest request) {
        return ApiResponse.success(org.springframework.http.HttpStatus.CREATED.value(),
            authService.register(request), "Registration successful");
    }

    /** Login with email-or-username + password. Returns issued JWT. */
    @PostMapping("/login")
    public ApiResponse<DuelCode_backend.dto.AuthResponse> login(@jakarta.validation.Valid @org.springframework.web.bind.annotation.RequestBody DuelCode_backend.dto.LoginRequest request) {
        return ApiResponse.success(authService.login(request));
    }

    /** Returns the currently authenticated user's non-sensitive profile. */
    @GetMapping("/me")
    public ApiResponse<UserDTO> me(Authentication authentication) {
        String email = authentication.getName();
        User user = userRepository.findByEmailWithRoles(email)
            .orElseThrow(() -> new ResourceNotFoundException("User not found with email: " + email));
        return ApiResponse.success(UserDTO.from(user));
    }

    private String extractToken(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            return header.substring(7);
        }
        return null;
    }
}
