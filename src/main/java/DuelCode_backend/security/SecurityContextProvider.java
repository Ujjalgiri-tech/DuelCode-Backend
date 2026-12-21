package DuelCode_backend.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * Provides utility methods to access the currently authenticated user's information
 * from Spring Security's SecurityContextHolder.
 * <p>
 * This component should be injected into services that need to know
 * the identity of the currently authenticated principal without
 * requiring the caller to pass the email/username as a parameter.
 * </p>
 */
@Component
public class SecurityContextProvider {

    /**
     * Returns the email of the currently authenticated user, or null if
     * no authentication context exists (e.g., unauthenticated request).
     * <p>
     * The authentication context is typically set by the JwtAuthenticationFilter
     * when a valid JWT bearer token is presented in the Authorization header.
     * </p>
     *
     * @return the user's email address, or null if not authenticated
     */
    public String getCurrentUserEmail() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return null;
        }
        Object principal = authentication.getPrincipal();
        if (principal instanceof org.springframework.security.core.userdetails.User) {
            return ((org.springframework.security.core.userdetails.User) principal).getUsername();
        }
        // Fallback: try to get name/email from other principal types
        return authentication.getName();
    }

    /**
     * Returns the full {@link Authentication} object for the current user,
     * or null if no authentication context exists.
     *
     * @return the Authentication object, or null
     */
    public Authentication getAuthentication() {
        return SecurityContextHolder.getContext().getAuthentication();
    }

    /**
     * Checks whether there is an authenticated user in the security context.
     *
     * @return true if the user is authenticated, false otherwise
     */
    public boolean isAuthenticated() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.isAuthenticated();
    }

    /**
     * Checks whether the current authenticated user has the specified role.
     *
     * @param roleName the role name to check (e.g. "ROLE_ADMIN", "ROLE_USER")
     * @return true if the current user has the role, false otherwise
     */
    public boolean hasRole(String roleName) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            return false;
        }
        return auth.getAuthorities().stream()
                .anyMatch(grantedAuthority -> grantedAuthority.getAuthority().equals(roleName));
    }
}