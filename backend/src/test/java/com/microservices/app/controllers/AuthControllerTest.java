package com.microservices.app.controllers;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.microservices.app.logging.SecurityAuditLogger;
import com.microservices.app.models.AppRole;
import com.microservices.app.models.Role;
import com.microservices.app.models.User;
import com.microservices.app.repositories.RoleRepository;
import com.microservices.app.repositories.UserRepository;
import com.microservices.app.security.jwt.JwtUtils;
import com.microservices.app.security.jwt.RefreshTokenService;
import com.microservices.app.security.jwt.TokenBlacklistService;
import com.microservices.app.security.RateLimitInterceptor;
import com.microservices.app.security.WebConfig;
import com.microservices.app.security.request.ForgotPasswordRequest;
import com.microservices.app.security.request.LoginRequest;
import com.microservices.app.security.request.ResetPasswordRequest;
import com.microservices.app.security.request.SignupRequest;
import com.microservices.app.security.services.impl.UserDetailsImpl;
import com.microservices.app.security.services.impl.UserDetailsServiceImpl;
import com.microservices.app.services.TotpService;
import com.microservices.app.services.UserService;
import com.microservices.app.utils.AuthUtil;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(
        value = AuthController.class,
        properties = "spring.application.jwtRefreshExpirationMs=604800000",
        excludeFilters = @ComponentScan.Filter(
                type = FilterType.ASSIGNABLE_TYPE,
                classes = {WebConfig.class, RateLimitInterceptor.class}
        )
)
@AutoConfigureMockMvc(addFilters = false)
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @MockitoBean
    private SecurityAuditLogger auditLogger;

    @MockitoBean
    private JwtUtils jwtUtils;

    @MockitoBean
    private AuthenticationManager authenticationManager;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private RoleRepository roleRepository;

    @MockitoBean
    private PasswordEncoder passwordEncoder;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private UserDetailsServiceImpl userDetailsService;

    @MockitoBean
    private RefreshTokenService refreshTokenService;

    @MockitoBean
    private TokenBlacklistService tokenBlacklistService;

    @MockitoBean
    private AuthUtil authUtil;

    @MockitoBean
    private TotpService totpService;

    @MockitoBean
    private com.microservices.app.repositories.PatientRepository patientRepository;

    @MockitoBean
    private com.microservices.app.security.services.impl.RateLimitServiceImpl rateLimitService;

    @MockitoBean
    private com.microservices.app.security.jwt.AuthEntryPointJwt unauthorizedHandler;

    @MockitoBean
    private com.microservices.app.config.OAuth2LoginSuccessHandler oAuth2LoginSuccessHandler;

    @Test
    void signinReturnsAccessTokenAndRefreshCookie() throws Exception {
        LoginRequest request = new LoginRequest();
        request.setUsername("alice");
        request.setPassword("Password1@");
        UserDetailsImpl principal = new UserDetailsImpl(
                1L,
                "alice",
                "alice@example.com",
                "encoded",
                false,
                List.of(new SimpleGrantedAuthority("ROLE_USER"))
        );
        Authentication authentication = new UsernamePasswordAuthenticationToken(
                principal,
                null,
                principal.getAuthorities()
        );
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenReturn(authentication);
        when(jwtUtils.generateTokenFromUsername(principal)).thenReturn("access-token");
        when(jwtUtils.generateRefreshToken(principal)).thenReturn("refresh-token");

        mockMvc.perform(post("/api/auth/public/signin")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("alice"))
                .andExpect(jsonPath("$.jwtToken").value("access-token"))
                .andExpect(jsonPath("$.roles[0]").value("ROLE_USER"))
                .andExpect(header().string("Set-Cookie", containsString("refreshToken=refresh-token")))
                .andExpect(header().string("Set-Cookie", containsString("HttpOnly")));

        verify(refreshTokenService).store("alice", "refresh-token");
        verify(auditLogger).logLoginSuccess(eq("alice"), any());
    }

    @Test
    void signinReturnsUnauthorizedForBadCredentials() throws Exception {
        LoginRequest request = new LoginRequest();
        request.setUsername("alice");
        request.setPassword("Password1@");
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenThrow(new BadCredentialsException("Bad credentials"));

        mockMvc.perform(post("/api/auth/public/signin")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Bad credentials"))
                .andExpect(jsonPath("$.status").value(false));

        verify(auditLogger).logLoginFailure(eq("alice"), any(), eq("Bad credentials"));
    }

    @Test
    void signupCreatesUserWhenUsernameAndEmailAreAvailable() throws Exception {
        SignupRequest request = new SignupRequest();
        request.setUsername("alice");
        request.setEmail("alice@example.com");
        request.setPassword("Password1@");
        request.setRole(Set.of("user"));
        Role userRole = new Role(AppRole.ROLE_USER);
        when(userRepository.existsByUserName("alice")).thenReturn(false);
        when(userRepository.existsByEmail("alice@example.com")).thenReturn(false);
        when(passwordEncoder.encode("Password1@")).thenReturn("encoded-password");
        when(roleRepository.findRoleByRoleName(AppRole.ROLE_USER)).thenReturn(Optional.of(userRole));
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User u = invocation.getArgument(0);
            u.setUserId(1L);
            return u;
        });

        mockMvc.perform(post("/api/auth/public/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("User registered successfully!"));

        verify(userRepository).save(any(User.class));
    }

    @Test
    void signupReturnsBadRequestWhenUsernameAlreadyExists() throws Exception {
        SignupRequest request = new SignupRequest();
        request.setUsername("alice");
        request.setEmail("alice@example.com");
        request.setPassword("Password1@");
        when(userRepository.existsByUserName("alice")).thenReturn(true);

        mockMvc.perform(post("/api/auth/public/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Error: Username is already taken!"));

        verifyNoInteractions(passwordEncoder);
    }

    @Test
    void refreshReturnsUnauthorizedWhenCookieIsMissing() throws Exception {
        mockMvc.perform(post("/api/auth/public/refresh"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("No refresh token"));
    }

    @Test
    void forgotPasswordReturnsSuccessWhenServiceAcceptsRequest() throws Exception {
        ForgotPasswordRequest request = new ForgotPasswordRequest("alice@example.com");

        mockMvc.perform(post("/api/auth/public/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Password reset email sent!"));

        verify(userService).generatePasswordResetToken("alice@example.com");
    }

    @Test
    void resetPasswordReturnsBadRequestWhenTokenIsRejected() throws Exception {
        ResetPasswordRequest request = new ResetPasswordRequest("reset-token-123", "Password1@");
        doThrow(new RuntimeException("Invalid password reset token"))
                .when(userService).resetPassword("reset-token-123", "Password1@");

        mockMvc.perform(post("/api/auth/public/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid password reset token"));
    }
}
