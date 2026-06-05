package com.microservices.app.security;

import com.microservices.app.models.AppRole;
import com.microservices.app.models.Role;
import com.microservices.app.repositories.RoleRepository;
import com.microservices.app.repositories.UserRepository;
import com.microservices.app.security.jwt.JwtUtils;
import com.microservices.app.security.jwt.TokenBlacklistService;
import com.microservices.app.security.services.impl.UserDetailsImpl;
import com.microservices.app.security.services.impl.UserDetailsServiceImpl;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import javax.crypto.SecretKey;
import java.util.Date;
import java.util.List;
import java.util.Optional;

import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Comprehensive SecurityConfig integration tests.
 * Tests the actual security filter chain configuration including:
 * - Public endpoint access
 * - Role-based access control (ADMIN vs USER)
 * - JWT authentication
 * - CSRF protection behavior
 * - Unauthenticated access restrictions
 */
@SpringBootTest
@AutoConfigureMockMvc
@DisplayName("SecurityConfig Integration Tests")
class SecurityConfigTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private RoleRepository roleRepository;

    @MockitoBean
    private UserDetailsServiceImpl userDetailsService;

    @MockitoBean
    private com.microservices.app.services.UserService userService;

    @MockitoBean
    private TokenBlacklistService tokenBlacklistService;

    @MockitoBean
    private com.microservices.app.security.services.impl.RateLimitServiceImpl rateLimitService;

    @MockitoBean
    private io.github.bucket4j.Bucket mockBucket;

    @MockitoBean
    private com.microservices.app.services.NoteService noteService;

    @MockitoBean
    private com.microservices.app.repositories.PatientRepository patientRepository;

    @Autowired
    private JwtUtils jwtUtils;

    @Value("${spring.application.jwtSecret}")
    private String jwtSecret;

    @Value("${spring.application.jwtExpirationMs}")
    private int jwtExpirationMs;

    private String validUserToken;
    private String validAdminToken;

    @BeforeEach
    void setUp() {
        // Create valid JWT tokens for testing
        validUserToken = generateTestToken("testuser", "ROLE_USER");
        validAdminToken = generateTestToken("admin", "ROLE_ADMIN");

        // Mock token blacklist service to allow all tokens by default
        when(tokenBlacklistService.isBlacklisted(anyString())).thenReturn(false);

        // Mock rate limit service to always allow requests
        when(mockBucket.tryConsume(1)).thenReturn(true);
        when(mockBucket.getAvailableTokens()).thenReturn(100L);
        when(rateLimitService.resolveBucket(anyString())).thenReturn(mockBucket);

        // Mock role repository
        Role userRole = new Role(AppRole.ROLE_USER);
        when(roleRepository.findRoleByRoleName(AppRole.ROLE_USER)).thenReturn(Optional.of(userRole));

        // Mock user repository save
        when(userRepository.save(any(com.microservices.app.models.User.class))).thenAnswer(invocation -> {
            com.microservices.app.models.User user = invocation.getArgument(0);
            if (user.getUserId() == null) {
                user.setUserId(99L); // Prevent NPE in generateMrn
            }
            return user;
        });

        // Mock note service create note
        when(noteService.createNoteForUser(any(), any())).thenAnswer(invocation -> {
            com.microservices.app.models.Note note = new com.microservices.app.models.Note();
            note.setId(1L);
            note.setContent(invocation.getArgument(1));
            note.setOwnerUsername(invocation.getArgument(0));
            return note;
        });
    }

    /**
     * Helper method to generate valid JWT tokens for testing
     */
    private String generateTestToken(String username, String role) {
        SecretKey key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(jwtSecret));
        return Jwts.builder()
                .subject(username)
                .claim("roles", role)
                .claim("is2faEnabled", false)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + jwtExpirationMs))
                .signWith(key)
                .compact();
    }

    /**
     * Helper method to create a test User entity
     */
    private com.microservices.app.models.User createTestUser(Long id, String username, String email, String roleName) {
        com.microservices.app.models.User user = new com.microservices.app.models.User();
        user.setUserId(id);
        user.setUserName(username);
        user.setEmail(email);
        user.setPassword("encoded");
        user.setAccountNonLocked(true);
        user.setAccountNonExpired(true);
        user.setCredentialsNonExpired(true);
        user.setEnabled(true);
        user.setTwoFactorEnabled(false);
        
        com.microservices.app.models.Role role = new com.microservices.app.models.Role();
        if (roleName.equals("ROLE_ADMIN")) {
            role.setRoleName(com.microservices.app.models.AppRole.ROLE_ADMIN);
        } else {
            role.setRoleName(com.microservices.app.models.AppRole.ROLE_USER);
        }
        user.setRole(role);
        
        return user;
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // PUBLIC ENDPOINT TESTS
    // ═══════════════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("Public Endpoint Access Tests")
    class PublicEndpointTests {

        @Test
        @DisplayName("Should allow unauthenticated access to /api/auth/public/signup")
        void signupEndpointIsPublic() throws Exception {
            String signupRequest = """
                {
                    "username": "newuser",
                    "email": "newuser@example.com",
                    "password": "Password1@",
                    "role": ["user"]
                }
                """;

            // Mock user repository to simulate user doesn't exist
            when(userRepository.existsByUserName("newuser")).thenReturn(false);
            when(userRepository.existsByEmail("newuser@example.com")).thenReturn(false);

            mockMvc.perform(post("/api/auth/public/signup")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(signupRequest))
                    .andExpect(status().isOk());
        }

        @Test
        @DisplayName("Should allow unauthenticated access to /api/auth/public/signin")
        void signinEndpointIsPublic() throws Exception {
            String loginRequest = """
                {
                    "username": "testuser",
                    "password": "password"
                }
                """;

            // Endpoint is accessible (will fail auth but that's expected)
            mockMvc.perform(post("/api/auth/public/signin")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(loginRequest))
                    .andExpect(status().isUnauthorized()); // Auth fails but endpoint is accessible
        }

        @Test
        @DisplayName("Should allow unauthenticated access to /api/csrf-token")
        void csrfTokenEndpointIsPublic() throws Exception {
            mockMvc.perform(get("/api/csrf-token"))
                    .andExpect(status().isOk());
        }

        @Test
        @DisplayName("Should allow unauthenticated access to /api/test")
        void testEndpointIsPublic() throws Exception {
            mockMvc.perform(get("/api/test"))
                    .andExpect(status().isOk());
        }
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // ADMIN ROLE TESTS
    // ═══════════════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("Admin Role Access Control Tests")
    class AdminRoleTests {

        @Test
        @DisplayName("Should allow ROLE_ADMIN to access /api/admin/** endpoints")
        void adminCanAccessAdminEndpoints() throws Exception {
            // Mock UserDetailsService to return admin user
            UserDetailsImpl adminUser = new UserDetailsImpl(
                    1L,
                    "admin",
                    "admin@example.com",
                    "encoded",
                    false,
                    List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))
            );
            when(userDetailsService.loadUserByUsername("admin")).thenReturn(adminUser);

            // Test access to admin endpoint - should not be forbidden
            mockMvc.perform(get("/api/admin/users")
                            .header("Authorization", "Bearer " + validAdminToken))
                    .andExpect(status().is(not(403))); // Not forbidden
        }

        @Test
        @DisplayName("Should deny ROLE_USER access to /api/admin/** endpoints")
        void userCannotAccessAdminEndpoints() throws Exception {
            // Mock UserDetailsService to return regular user
            UserDetailsImpl regularUser = new UserDetailsImpl(
                    2L,
                    "testuser",
                    "testuser@example.com",
                    "encoded",
                    false,
                    List.of(new SimpleGrantedAuthority("ROLE_USER"))
            );
            when(userDetailsService.loadUserByUsername("testuser")).thenReturn(regularUser);

            mockMvc.perform(get("/api/admin/users")
                            .header("Authorization", "Bearer " + validUserToken))
                    .andExpect(status().isForbidden());
        }

        @Test
        @DisplayName("Should deny unauthenticated access to /api/admin/** endpoints")
        void unauthenticatedCannotAccessAdminEndpoints() throws Exception {
            mockMvc.perform(get("/api/admin/users"))
                    .andExpect(status().is(not(200))); // Should not be OK
        }
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // PROTECTED ENDPOINT TESTS
    // ═══════════════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("Protected Endpoint Access Tests")
    class ProtectedEndpointTests {

        @Test
        @DisplayName("Should deny unauthenticated access to /api/auth/user")
        void unauthenticatedCannotAccessUserEndpoint() throws Exception {
            mockMvc.perform(get("/api/auth/user"))
                    .andExpect(status().is(not(200))); // Should not be OK
        }

        @Test
        @DisplayName("Should allow authenticated user to access /api/auth/user")
        void authenticatedCanAccessUserEndpoint() throws Exception {
            UserDetailsImpl user = new UserDetailsImpl(
                    1L,
                    "testuser",
                    "testuser@example.com",
                    "encoded",
                    false,
                    List.of(new SimpleGrantedAuthority("ROLE_USER"))
            );
            when(userDetailsService.loadUserByUsername("testuser")).thenReturn(user);
            
            // Mock UserService to return a User entity
            com.microservices.app.models.User userEntity = createTestUser(1L, "testuser", "testuser@example.com", "ROLE_USER");
            when(userService.findByUsername("testuser")).thenReturn(userEntity);

            mockMvc.perform(get("/api/auth/user")
                            .header("Authorization", "Bearer " + validUserToken))
                    .andExpect(status().isOk());
        }

        @Test
        @DisplayName("Should deny unauthenticated access to /api/notes")
        void unauthenticatedCannotAccessNotes() throws Exception {
            mockMvc.perform(get("/api/notes"))
                    .andExpect(status().is(not(200))); // Should not be OK
        }

        @Test
        @DisplayName("Should allow authenticated user to access /api/notes")
        void authenticatedCanAccessNotes() throws Exception {
            UserDetailsImpl user = new UserDetailsImpl(
                    1L,
                    "testuser",
                    "testuser@example.com",
                    "encoded",
                    false,
                    List.of(new SimpleGrantedAuthority("ROLE_USER"))
            );
            when(userDetailsService.loadUserByUsername("testuser")).thenReturn(user);

            mockMvc.perform(get("/api/notes")
                            .header("Authorization", "Bearer " + validUserToken))
                    .andExpect(status().isOk());
        }
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // JWT AUTHENTICATION TESTS
    // ═══════════════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("JWT Authentication Tests")
    class JwtAuthenticationTests {

        @Test
        @DisplayName("Should accept valid JWT token in Authorization header")
        void validJwtTokenIsAccepted() throws Exception {
            UserDetailsImpl user = new UserDetailsImpl(
                    1L,
                    "testuser",
                    "testuser@example.com",
                    "encoded",
                    false,
                    List.of(new SimpleGrantedAuthority("ROLE_USER"))
            );
            when(userDetailsService.loadUserByUsername("testuser")).thenReturn(user);
            
            // Mock UserService to return a User entity
            com.microservices.app.models.User userEntity = createTestUser(1L, "testuser", "testuser@example.com", "ROLE_USER");
            when(userService.findByUsername("testuser")).thenReturn(userEntity);

            mockMvc.perform(get("/api/auth/user")
                            .header("Authorization", "Bearer " + validUserToken))
                    .andExpect(status().isOk());
        }

        @Test
        @DisplayName("Should reject request with invalid JWT token")
        void invalidJwtTokenIsRejected() throws Exception {
            mockMvc.perform(get("/api/auth/user")
                            .header("Authorization", "Bearer invalid.jwt.token"))
                    .andExpect(status().is(not(200))); // Should not be OK
        }

        @Test
        @DisplayName("Should reject request with malformed Authorization header")
        void malformedAuthHeaderIsRejected() throws Exception {
            mockMvc.perform(get("/api/auth/user")
                            .header("Authorization", "InvalidFormat token"))
                    .andExpect(status().is(not(200))); // Should not be OK
        }

        @Test
        @DisplayName("Should reject request without Authorization header")
        void missingAuthHeaderIsRejected() throws Exception {
            mockMvc.perform(get("/api/auth/user"))
                    .andExpect(status().is(not(200))); // Should not be OK
        }

        @Test
        @DisplayName("Should reject blacklisted JWT token")
        void blacklistedTokenIsRejected() throws Exception {
            when(tokenBlacklistService.isBlacklisted(anyString())).thenReturn(true);

            // Blacklisted token should be rejected (either 401 or 302 redirect)
            // The exact status depends on whether authenticationEntryPoint is configured
            mockMvc.perform(get("/api/auth/user")
                            .header("Authorization", "Bearer " + validUserToken))
                    .andExpect(status().is(not(200))); // Should not be OK
        }
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // CSRF PROTECTION TESTS
    // ═══════════════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("CSRF Protection Tests")
    class CsrfProtectionTests {

        @Test
        @DisplayName("Should not require CSRF token for JWT-authenticated endpoints")
        void jwtEndpointsDoNotRequireCsrf() throws Exception {
            UserDetailsImpl user = new UserDetailsImpl(
                    1L,
                    "testuser",
                    "testuser@example.com",
                    "encoded",
                    false,
                    List.of(new SimpleGrantedAuthority("ROLE_USER"))
            );
            when(userDetailsService.loadUserByUsername("testuser")).thenReturn(user);

            // POST to JWT-protected endpoint without CSRF token should work
            mockMvc.perform(post("/api/notes")
                            .header("Authorization", "Bearer " + validUserToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"content\": \"Test note\"}"))
                    .andExpect(status().isOk());
        }

        @Test
        @DisplayName("Should not require CSRF token for /api/auth/public/signin")
        void signinDoesNotRequireCsrf() throws Exception {
            String loginRequest = """
                {
                    "username": "testuser",
                    "password": "password"
                }
                """;

            // POST without CSRF token should work (auth will fail but CSRF not required)
            mockMvc.perform(post("/api/auth/public/signin")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(loginRequest))
                    .andExpect(status().isUnauthorized()); // Auth fails but CSRF not required
        }

        @Test
        @DisplayName("Should not require CSRF token for /api/auth/public/signup")
        void signupDoesNotRequireCsrf() throws Exception {
            String signupRequest = """
                {
                    "username": "newuser",
                    "email": "newuser@example.com",
                    "password": "Password1@",
                    "role": ["user"]
                }
                """;

            when(userRepository.existsByUserName("newuser")).thenReturn(false);
            when(userRepository.existsByEmail("newuser@example.com")).thenReturn(false);

            // POST without CSRF token should work
            mockMvc.perform(post("/api/auth/public/signup")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(signupRequest))
                    .andExpect(status().isOk());
        }

        @Test
        @DisplayName("Should not require CSRF token for admin endpoints with JWT")
        void adminEndpointsDoNotRequireCsrf() throws Exception {
            UserDetailsImpl adminUser = new UserDetailsImpl(
                    1L,
                    "admin",
                    "admin@example.com",
                    "encoded",
                    false,
                    List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))
            );
            when(userDetailsService.loadUserByUsername("admin")).thenReturn(adminUser);

            // POST to admin endpoint without CSRF token should work with JWT
            mockMvc.perform(post("/api/admin/update-role")
                            .header("Authorization", "Bearer " + validAdminToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"username\": \"user\", \"role\": \"ADMIN\"}"))
                    .andExpect(status().is(not(403))); // Should not be forbidden due to CSRF
        }
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // SECURITY HEADERS TESTS
    // ═══════════════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("Security Headers Tests")
    class SecurityHeadersTests {

        @Test
        @DisplayName("Should include X-Content-Type-Options header")
        void includesContentTypeOptionsHeader() throws Exception {
            mockMvc.perform(get("/api/test"))
                    .andExpect(header().string("X-Content-Type-Options", "nosniff"));
        }

        @Test
        @DisplayName("Should include X-Frame-Options header")
        void includesFrameOptionsHeader() throws Exception {
            mockMvc.perform(get("/api/test"))
                    .andExpect(header().string("X-Frame-Options", "DENY"));
        }

        @Test
        @DisplayName("Should include Cache-Control header")
        void includesCacheControlHeader() throws Exception {
            mockMvc.perform(get("/api/test"))
                    .andExpect(header().exists("Cache-Control"));
        }

        @Test
        @DisplayName("Should include Content-Security-Policy header")
        void includesContentSecurityPolicyHeader() throws Exception {
            mockMvc.perform(get("/api/test"))
                    .andExpect(header().exists("Content-Security-Policy"))
                    .andExpect(header().string("Content-Security-Policy", 
                            org.hamcrest.Matchers.containsString("default-src 'self'")));
        }

        @Test
        @DisplayName("Should include Referrer-Policy header")
        void includesReferrerPolicyHeader() throws Exception {
            mockMvc.perform(get("/api/test"))
                    .andExpect(header().string("Referrer-Policy", "strict-origin-when-cross-origin"));
        }

        @Test
        @DisplayName("Should include Permissions-Policy header")
        void includesPermissionsPolicyHeader() throws Exception {
            mockMvc.perform(get("/api/test"))
                    .andExpect(header().exists("Permissions-Policy"))
                    .andExpect(header().string("Permissions-Policy", 
                            org.hamcrest.Matchers.containsString("camera=()")));
        }
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // CROSS-CUTTING SECURITY TESTS
    // ═══════════════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("Cross-Cutting Security Tests")
    class CrossCuttingSecurityTests {

        @Test
        @DisplayName("Should enforce stateless session management")
        void sessionIsStateless() throws Exception {
            // Make multiple requests - session should not be created
            mockMvc.perform(get("/api/test"))
                    .andExpect(status().isOk())
                    .andExpect(request().sessionAttributeDoesNotExist("SPRING_SECURITY_CONTEXT"));
        }

        @Test
        @DisplayName("Should allow both USER and ADMIN roles to access user endpoints")
        void bothRolesCanAccessUserEndpoints() throws Exception {
            // Test with USER role
            UserDetailsImpl user = new UserDetailsImpl(
                    1L,
                    "testuser",
                    "testuser@example.com",
                    "encoded",
                    false,
                    List.of(new SimpleGrantedAuthority("ROLE_USER"))
            );
            when(userDetailsService.loadUserByUsername("testuser")).thenReturn(user);
            
            // Mock UserService for testuser
            com.microservices.app.models.User userEntity = createTestUser(1L, "testuser", "testuser@example.com", "ROLE_USER");
            when(userService.findByUsername("testuser")).thenReturn(userEntity);

            mockMvc.perform(get("/api/auth/user")
                            .header("Authorization", "Bearer " + validUserToken))
                    .andExpect(status().isOk());

            // Test with ADMIN role
            UserDetailsImpl admin = new UserDetailsImpl(
                    2L,
                    "admin",
                    "admin@example.com",
                    "encoded",
                    false,
                    List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))
            );
            when(userDetailsService.loadUserByUsername("admin")).thenReturn(admin);
            
            // Mock UserService for admin
            com.microservices.app.models.User adminEntity = createTestUser(2L, "admin", "admin@example.com", "ROLE_ADMIN");
            when(userService.findByUsername("admin")).thenReturn(adminEntity);

            mockMvc.perform(get("/api/auth/user")
                            .header("Authorization", "Bearer " + validAdminToken))
                    .andExpect(status().isOk());
        }

        @Test
        @DisplayName("Should handle OPTIONS requests for CORS preflight")
        void handlesCorsPreflightRequests() throws Exception {
            mockMvc.perform(options("/api/auth/user")
                            .header("Origin", "http://localhost:3000")
                            .header("Access-Control-Request-Method", "GET"))
                    .andExpect(status().isOk());
        }
    }
}
