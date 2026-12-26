package DuelCode_backend.config;

import DuelCode_backend.security.JwtAccessDeniedHandler;
import DuelCode_backend.security.JwtAuthenticationEntryPoint;
import DuelCode_backend.security.JwtAuthenticationFilter;
import DuelCode_backend.security.OAuth2AuthenticationFailureHandler;
import DuelCode_backend.security.OAuth2AuthenticationSuccessHandler;
import DuelCode_backend.service.CustomOAuth2UserService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity(securedEnabled = true, jsr250Enabled = true)
public class SecurityConfig {

    private static final String ROLE_ADMIN = "ADMIN";

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final JwtAuthenticationEntryPoint jwtAuthenticationEntryPoint;
    private final JwtAccessDeniedHandler jwtAccessDeniedHandler;
    private final OAuth2AuthenticationSuccessHandler oAuth2AuthenticationSuccessHandler;
    private final OAuth2AuthenticationFailureHandler oAuth2AuthenticationFailureHandler;
    private final CustomOAuth2UserService customOAuth2UserService;

    public SecurityConfig(JwtAuthenticationFilter jwtAuthenticationFilter,
                          JwtAuthenticationEntryPoint jwtAuthenticationEntryPoint,
                          JwtAccessDeniedHandler jwtAccessDeniedHandler,
                          OAuth2AuthenticationSuccessHandler oAuth2AuthenticationSuccessHandler,
                          OAuth2AuthenticationFailureHandler oAuth2AuthenticationFailureHandler,
                          CustomOAuth2UserService customOAuth2UserService) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
        this.jwtAuthenticationEntryPoint = jwtAuthenticationEntryPoint;
        this.jwtAccessDeniedHandler = jwtAccessDeniedHandler;
        this.oAuth2AuthenticationSuccessHandler = oAuth2AuthenticationSuccessHandler;
        this.oAuth2AuthenticationFailureHandler = oAuth2AuthenticationFailureHandler;
        this.customOAuth2UserService = customOAuth2UserService;
    }

    /** Stateless JWT-protected API chain for all /api/** endpoints. */
    @Bean
    @Order(1)
    public SecurityFilterChain apiFilterChain(HttpSecurity http) throws Exception {
        http
            .securityMatcher("/api/**")
            .csrf(csrf -> csrf.disable())
            .cors(Customizer.withDefaults())
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                // Authentication (public)
                .requestMatchers(HttpMethod.POST, "/api/auth/logout").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/auth/register").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/auth/verify-email").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/auth/resend-otp").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/auth/login").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/auth/request-login-otp").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/auth/verify-login-otp").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/auth/refresh").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/auth/forgot-password").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/auth/otp-delivery/**").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/auth/reset-password").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/auth/oauth2/exchange").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/auth/change-password-on-first-login").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/auth/me").authenticated()
                .requestMatchers(HttpMethod.POST, "/api/auth/change-password").authenticated()
                // Current user profile
                .requestMatchers(HttpMethod.GET, "/api/users/me").authenticated()
                .requestMatchers(HttpMethod.PUT, "/api/users/me").authenticated()
                .requestMatchers(HttpMethod.GET, "/api/users/me/preferences").authenticated()
                .requestMatchers(HttpMethod.PUT, "/api/users/me/preferences").authenticated()
                .requestMatchers(HttpMethod.GET, "/api/users/exists").authenticated()
                .requestMatchers(HttpMethod.POST, "/api/users/me/avatar").authenticated()
                .requestMatchers(HttpMethod.DELETE, "/api/users/me/avatar").authenticated()
                .requestMatchers("/api/users/me/email/**").authenticated()
                // Admin-only user management
                .requestMatchers(HttpMethod.GET, "/api/users").hasRole(ROLE_ADMIN)
                .requestMatchers(HttpMethod.DELETE, "/api/users/**").hasRole(ROLE_ADMIN)
                .requestMatchers(HttpMethod.POST, "/api/users/**").hasRole(ROLE_ADMIN)
                .requestMatchers(HttpMethod.PUT, "/api/users/{id}").hasRole(ROLE_ADMIN)
                .requestMatchers(HttpMethod.GET, "/api/users/{id}").authenticated()
                // Problems: read for authenticated users, write for admin
                .requestMatchers(HttpMethod.GET, "/api/problems/**").authenticated()
                .requestMatchers(HttpMethod.POST, "/api/problems").hasRole(ROLE_ADMIN)
                .requestMatchers(HttpMethod.PUT, "/api/problems/**").hasRole(ROLE_ADMIN)
                .requestMatchers(HttpMethod.DELETE, "/api/problems/**").hasRole(ROLE_ADMIN)
                // Test cases: public samples readable by authenticated; management admin-only
                .requestMatchers(HttpMethod.GET, "/api/testcases/**").authenticated()
                .requestMatchers(HttpMethod.POST, "/api/testcases").hasRole(ROLE_ADMIN)
                .requestMatchers(HttpMethod.PUT, "/api/testcases/**").hasRole(ROLE_ADMIN)
                .requestMatchers(HttpMethod.DELETE, "/api/testcases/**").hasRole(ROLE_ADMIN)
                // Submissions: authenticated; per-user ownership enforced in service; admin for cross-user
                .requestMatchers(HttpMethod.POST, "/api/submissions").authenticated()
                .requestMatchers(HttpMethod.GET, "/api/submissions/**").authenticated()
                // Question bank: read for authenticated users
                .requestMatchers(HttpMethod.GET, "/api/questions/**").authenticated()
                // Public landing / Level 1 preview (catalog, public samples, languages)
                .requestMatchers(HttpMethod.GET, "/api/public/**").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/code/languages").permitAll()
                // Languages: read for authenticated users (no Judge0 credentials exposed)
                .requestMatchers(HttpMethod.GET, "/api/languages/**").authenticated()
                // Guest run/debug for public Level 1: custom input only, per-IP rate limited; submit stays protected
                .requestMatchers(HttpMethod.POST, "/api/code/guest/run").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/code/guest/debug").permitAll()
                // Code execution: authenticated + per-user rate limited
                .requestMatchers(HttpMethod.POST, "/api/code/run").authenticated()
                .requestMatchers(HttpMethod.POST, "/api/code/debug").authenticated()
                .requestMatchers(HttpMethod.POST, "/api/code/submit").authenticated()
                // Challenges / invitations: authenticated
                .requestMatchers("/api/challenges/**").authenticated()
                // Contests: authenticated; management admin-only
                .requestMatchers(HttpMethod.GET, "/api/contests/**").authenticated()
                .requestMatchers(HttpMethod.POST, "/api/contests").hasRole(ROLE_ADMIN)
                .requestMatchers(HttpMethod.PUT, "/api/contests/**").hasRole(ROLE_ADMIN)
                .requestMatchers(HttpMethod.DELETE, "/api/contests/**").hasRole(ROLE_ADMIN)
                .requestMatchers(HttpMethod.POST, "/api/contests/{id}/register").authenticated()
                .requestMatchers(HttpMethod.POST, "/api/contests/{id}/unregister").authenticated()
                // Admin-only
                .requestMatchers("/api/admin/**").hasRole(ROLE_ADMIN)
                // Leaderboard: authenticated
                .requestMatchers("/api/leaderboard/**").authenticated()
                // Adaptive learning: authenticated (ownership in service); admin overview admin-only
                .requestMatchers(HttpMethod.GET, "/api/learning/admin/**").hasRole(ROLE_ADMIN)
                .requestMatchers("/api/learning/**").authenticated()
                .requestMatchers("/api/recommendations/**").authenticated()
                .anyRequest().authenticated()
            )
            .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint(jwtAuthenticationEntryPoint)
                .accessDeniedHandler(jwtAccessDeniedHandler));
        return http.build();
    }

    /** OAuth2 (Google) login chain. Session used for OAuth2 state (secure cookies). */
    @Bean
    @Order(2)
    public SecurityFilterChain oAuth2FilterChain(HttpSecurity http) throws Exception {
        http
            .securityMatcher("/oauth2/**", "/login/oauth2/**")
            .csrf(csrf -> csrf.disable())
            .authorizeHttpRequests(auth -> auth.anyRequest().permitAll())
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED))
            .oauth2Login(oauth2 -> oauth2
                .userInfoEndpoint(ui -> ui.userService(customOAuth2UserService))
                .successHandler(oAuth2AuthenticationSuccessHandler)
                .failureHandler(oAuth2AuthenticationFailureHandler));
        return http.build();
    }

    /** Permissive chain for everything else (static resources, root, health). */
    @Bean
    @Order(3)
    public SecurityFilterChain publicFilterChain(HttpSecurity http) throws Exception {
        http
            .securityMatcher("/**")
            .authorizeHttpRequests(auth -> auth.anyRequest().permitAll());
        return http.build();
    }

}

