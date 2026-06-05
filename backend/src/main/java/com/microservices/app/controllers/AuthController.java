package com.microservices.app.controllers;


import com.microservices.app.models.AppRole;
import com.microservices.app.models.MedicalRecord;
import com.microservices.app.models.Patient;
import com.microservices.app.models.Role;
import com.microservices.app.models.User;
import com.microservices.app.repositories.PatientRepository;
import com.microservices.app.repositories.RoleRepository;
import com.microservices.app.repositories.UserRepository;
import com.microservices.app.logging.SecurityAuditLogger;
import com.microservices.app.security.jwt.JwtUtils;
import com.microservices.app.security.jwt.RefreshTokenService;
import com.microservices.app.security.jwt.TokenBlacklistService;
import com.microservices.app.security.request.LoginRequest;
import com.microservices.app.security.request.SignupRequest;
import com.microservices.app.security.request.ForgotPasswordRequest;
import com.microservices.app.security.request.ResetPasswordRequest;
import com.microservices.app.security.request.Verify2FARequest;
import com.microservices.app.security.request.Verify2FALoginRequest;
import com.microservices.app.security.response.LoginResponse;
import com.microservices.app.security.response.MessageResponse;
import com.microservices.app.security.response.UserInfoResponse;
import com.microservices.app.security.services.impl.UserDetailsImpl;
import com.microservices.app.security.services.impl.UserDetailsServiceImpl;
import com.microservices.app.services.TotpService;
import com.microservices.app.services.UserService;
import com.microservices.app.utils.AuthUtil;
import com.warrenstrange.googleauth.GoogleAuthenticatorKey;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.util.StringUtils;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/auth")
@Validated
@Tag(name = "Authentication", description = "User authentication, registration, and account management endpoints")
public class AuthController {

    private static final Logger logger = LoggerFactory.getLogger(AuthController.class);

    @Autowired
    private SecurityAuditLogger auditLogger;

    @Autowired
    JwtUtils jwtUtils;

    @Autowired
    AuthenticationManager authenticationManager;

    @Autowired
    UserRepository userRepository;

    @Autowired
    PatientRepository patientRepository;

    @Autowired
    RoleRepository roleRepository;

    @Autowired
    PasswordEncoder passwordEncoder;

    @Autowired
    UserService userService;

    @Autowired
    UserDetailsServiceImpl userDetailsService;

    @Autowired
    RefreshTokenService refreshTokenService;

    @Autowired
    TokenBlacklistService tokenBlacklistService;

    @Autowired
    AuthUtil authUtil;

    @Autowired
    TotpService totpService;

    @Value("${spring.application.jwtRefreshExpirationMs}")
    private long refreshExpirationMs;

    @Operation(
        summary = "User login",
        description = "Authenticate user with username and password. Returns JWT access token in response body and refresh token as HttpOnly cookie. Public endpoint - no authentication required.",
        security = {}
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200",
            description = "Login successful - Returns access token and sets refresh token cookie",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = LoginResponse.class)
            )
        ),
        @ApiResponse(
            responseCode = "401",
            description = "Unauthorized - Invalid username or password",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = MessageResponse.class)
            )
        )
    })
    @PostMapping("/public/signin")
    public ResponseEntity<?> authenticateUser(
        @Parameter(description = "User login credentials", required = true)
        @Valid @RequestBody LoginRequest loginRequest, 
        @Parameter(hidden = true) HttpServletRequest request, 
        @Parameter(hidden = true) HttpServletResponse response) {
        String ip = request.getRemoteAddr();
        logger.info("Login attempt for user: {}", loginRequest.getUsername());

        Authentication authentication;
        try {
            authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            loginRequest.getUsername(), loginRequest.getPassword()));
        } catch (AuthenticationException e) {
            auditLogger.logLoginFailure(loginRequest.getUsername(), ip, e.getMessage());
            logger.warn("Login failed for user {}: {}", loginRequest.getUsername(), e.getMessage());
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "Bad credentials", "status", false));
        }

        SecurityContextHolder.getContext().setAuthentication(authentication);
        UserDetailsImpl userDetails = (UserDetailsImpl) authentication.getPrincipal();

        // Access token — short lived, in response body
        String accessToken = jwtUtils.generateTokenFromUsername(userDetails);

        // Refresh token — long lived, HttpOnly cookie, stored in Redis
        String refreshToken = jwtUtils.generateRefreshToken(userDetails);
        refreshTokenService.store(userDetails.getUsername(), refreshToken);
        addRefreshTokenCookie(response, refreshToken);

        List<String> roles = userDetails.getAuthorities().stream()
                .map(a -> a.getAuthority())
                .collect(Collectors.toList());

        auditLogger.logLoginSuccess(loginRequest.getUsername(), ip);
        logger.info("User {} logged in successfully", loginRequest.getUsername());

        return ResponseEntity.ok(new LoginResponse(userDetails.getUsername(), roles, accessToken));
    }

    @Operation(
        summary = "Refresh access token",
        description = "Exchange a valid refresh token (from HttpOnly cookie) for a new access token and refresh token pair. Implements token rotation for security. Public endpoint - uses refresh token cookie for authentication.",
        security = {}
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200",
            description = "Token refreshed successfully - Returns new access token and sets new refresh token cookie",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = LoginResponse.class)
            )
        ),
        @ApiResponse(
            responseCode = "401",
            description = "Unauthorized - Missing, invalid, expired, or reused refresh token. Token reuse triggers session revocation."
        )
    })
    @PostMapping("/public/refresh")
    public ResponseEntity<?> refreshToken(
        @Parameter(hidden = true) HttpServletRequest request,
        @Parameter(hidden = true) HttpServletResponse response) {
        String refreshToken = extractRefreshTokenFromCookie(request);

        if (refreshToken == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "No refresh token"));
        }

        // Not in Redis — either expired or already rotated
        // If already rotated, this is a reuse attack — revoke all sessions
        if (!refreshTokenService.validate(refreshToken)) {
            try {
                String username = jwtUtils.getUserNameFromJwtToken(refreshToken);
                refreshTokenService.deleteAllForUser(username);
                auditLogger.logSuspiciousActivity(
                        "Refresh token reuse detected — all sessions revoked", request.getRemoteAddr());
            } catch (Exception ignored) {}

            clearRefreshTokenCookie(response);
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "Refresh token invalid or reused"));
        }

        // Valid — rotate: delete old, issue new pair
        String username = jwtUtils.getUserNameFromJwtToken(refreshToken);
        refreshTokenService.delete(refreshToken);

        UserDetailsImpl userDetails =
                (UserDetailsImpl) userDetailsService.loadUserByUsername(username);

        String newAccessToken  = jwtUtils.generateTokenFromUsername(userDetails);
        String newRefreshToken = jwtUtils.generateRefreshToken(userDetails);
        refreshTokenService.store(username, newRefreshToken);
        addRefreshTokenCookie(response, newRefreshToken);

        List<String> roles = userDetails.getAuthorities().stream()
                .map(a -> a.getAuthority())
                .collect(Collectors.toList());

        logger.info("Token refreshed for user: {}", username);
        return ResponseEntity.ok(new LoginResponse(username, roles, newAccessToken));
    }

    @Operation(
        summary = "User registration",
        description = "Register a new user account. Creates user with default USER role and automatically creates associated patient profile. Public endpoint - no authentication required.",
        security = {}
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200",
            description = "User registered successfully",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = MessageResponse.class)
            )
        ),
        @ApiResponse(
            responseCode = "400",
            description = "Bad request - Username or email already exists, or validation failed",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = MessageResponse.class)
            )
        )
    })
    @PostMapping("/public/signup")
    public ResponseEntity<?> registerUser(
        @Parameter(description = "User registration details", required = true)
        @Valid @RequestBody SignupRequest signUpRequest, 
        @Parameter(hidden = true) HttpServletRequest request) {
        String ip = request.getRemoteAddr();
        logger.info("User registration attempt for username: {}, email: {}", signUpRequest.getUsername(), signUpRequest.getEmail());
        
        if (userRepository.existsByUserName(signUpRequest.getUsername())) {
            logger.warn("Registration failed - username already taken: {}", signUpRequest.getUsername());
            return ResponseEntity.badRequest().body(new MessageResponse("Error: Username is already taken!"));
        }

        if (userRepository.existsByEmail(signUpRequest.getEmail())) {
            logger.warn("Registration failed - email already in use: {}", signUpRequest.getEmail());
            return ResponseEntity.badRequest().body(new MessageResponse("Error: Email is already in use!"));
        }

        // Create new user's account
        User user = new User(signUpRequest.getUsername(),
                signUpRequest.getEmail(),
                passwordEncoder.encode(signUpRequest.getPassword()));

        Set<String> strRoles = signUpRequest.getRole();
        Role role;

        if (strRoles == null || strRoles.isEmpty()) {
            role = roleRepository.findRoleByRoleName(AppRole.ROLE_USER)
                    .orElseThrow(() -> new RuntimeException("Error: Role is not found."));
        } else {
            String roleStr = strRoles.iterator().next();
            if (roleStr.equals("admin")) {
                role = roleRepository.findRoleByRoleName(AppRole.ROLE_ADMIN)
                        .orElseThrow(() -> new RuntimeException("Error: Role is not found."));
            } else {
                role = roleRepository.findRoleByRoleName(AppRole.ROLE_USER)
                        .orElseThrow(() -> new RuntimeException("Error: Role is not found."));
            }

            user.setAccountNonLocked(true);
            user.setAccountNonExpired(true);
            user.setCredentialsNonExpired(true);
            user.setEnabled(true);
            user.setCredentialsExpiryDate(LocalDate.now().plusYears(1));
            user.setAccountExpiryDate(LocalDate.now().plusYears(1));
            user.setTwoFactorEnabled(false);
            user.setSignUpMethod("email");
        }
        user.setRole(role);
        User savedUser = userRepository.save(user);
        createPatientProfileFor(savedUser);

        logger.info("User registered successfully: username={}, email={}, role={}", 
                signUpRequest.getUsername(), signUpRequest.getEmail(), role.getRoleName());

        return ResponseEntity.ok(new MessageResponse("User registered successfully!"));
    }

    private void createPatientProfileFor(User user) {
        if (patientRepository.findByUser(user).isPresent()) {
            return;
        }

        Patient patient = new Patient(generateMrn(user), user);
        MedicalRecord medicalRecord = new MedicalRecord(patient.getMrn(), patient);
        patient.setMedicalRecord(medicalRecord);
        patientRepository.save(patient);
    }

    private String generateMrn(User user) {
        if (user.getUserId() == null) {
            return "MRN-" + LocalDate.now().getYear() + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        }
        return "MRN-" + LocalDate.now().getYear() + "-" + String.format("%08d", user.getUserId());
    }

    @Operation(
        summary = "User logout",
        description = "Logout current user. Blacklists the access token and deletes the refresh token from Redis. Clears refresh token cookie. Requires valid JWT token.",
        security = @SecurityRequirement(name = "bearerAuth")
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200",
            description = "Logged out successfully"
        ),
        @ApiResponse(
            responseCode = "401",
            description = "Unauthorized - Invalid or missing JWT token"
        )
    })
    @PostMapping("/public/logout")
    public ResponseEntity<?> logout(
        @Parameter(hidden = true) HttpServletRequest request,
        @Parameter(hidden = true) HttpServletResponse response) {
        // Blacklist current access token for its remaining lifetime
        String accessToken = extractAccessTokenFromHeader(request);
        if (StringUtils.hasText(accessToken) && jwtUtils.validateJwtToken(accessToken)) {
            String jti = jwtUtils.getJtiFromToken(accessToken);
            long ttl  = jwtUtils.getRemainingTtlSeconds(accessToken);
            tokenBlacklistService.blacklist(jti, ttl);
        }

        // Delete refresh token from Redis + clear cookie
        String refreshToken = extractRefreshTokenFromCookie(request);
        if (refreshToken != null) {
            refreshTokenService.delete(refreshToken);
        }
        clearRefreshTokenCookie(response);

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String username = auth != null ? auth.getName() : "unknown";
        auditLogger.logLogout(username, request.getRemoteAddr());
        logger.info("User {} logged out", username);

        return ResponseEntity.ok(Map.of("message", "Logged out successfully"));
    }


    @Operation(
        summary = "Get current user details",
        description = "Retrieve detailed information about the authenticated user. Requires valid JWT token.",
        security = @SecurityRequirement(name = "bearerAuth")
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200",
            description = "User details retrieved successfully",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = UserInfoResponse.class)
            )
        ),
        @ApiResponse(
            responseCode = "401",
            description = "Unauthorized - Invalid or missing JWT token"
        ),
        @ApiResponse(
            responseCode = "404",
            description = "User not found"
        )
    })
    @GetMapping("/user")
    public ResponseEntity<?> getUserDetails(
        @Parameter(hidden = true) @AuthenticationPrincipal UserDetails userDetails, 
        @Parameter(hidden = true) HttpServletRequest request) {
        String username = userDetails.getUsername();
        String ip = request.getRemoteAddr();
        logger.info("User {} retrieving their details from IP: {}", username, ip);
        
        try {
            User user = userService.findByUsername(username);
            String mrn = null;
            var patientOpt = patientRepository.findByUser(user);
            if (patientOpt.isPresent()) {
                mrn = patientOpt.get().getMrn();
            }

            List<String> roles = userDetails.getAuthorities().stream()
                    .map(item -> item.getAuthority())
                    .collect(Collectors.toList());

            UserInfoResponse response = new UserInfoResponse(
                    user.getUserId(),
                    mrn,
                    user.getUserName(),
                    user.getEmail(),
                    user.isAccountNonLocked(),
                    user.isAccountNonExpired(),
                    user.isCredentialsNonExpired(),
                    user.isEnabled(),
                    user.getCredentialsExpiryDate(),
                    user.getAccountExpiryDate(),
                    user.isTwoFactorEnabled(),
                    roles
            );

            logger.debug("User details retrieved successfully for: {}", username);
            return ResponseEntity.ok().body(response);
        } catch (Exception e) {
            logger.error("Failed to retrieve user details for {}: {}", username, e.getMessage(), e);
            throw e;
        }
    }

    @Operation(
        summary = "Get current username",
        description = "Retrieve the username of the authenticated user. Returns empty string if not authenticated. Requires valid JWT token.",
        security = @SecurityRequirement(name = "bearerAuth")
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200",
            description = "Username retrieved successfully",
            content = @Content(
                mediaType = "text/plain",
                schema = @Schema(implementation = String.class, example = "john_doe")
            )
        ),
        @ApiResponse(
            responseCode = "401",
            description = "Unauthorized - Invalid or missing JWT token"
        )
    })
    @GetMapping("/username")
    public String currentUserName(
        @Parameter(hidden = true) @AuthenticationPrincipal UserDetails userDetails, 
        @Parameter(hidden = true) HttpServletRequest request) {
        String username = (userDetails != null) ? userDetails.getUsername() : "";
        String ip = request.getRemoteAddr();
        logger.debug("Username request from IP: {} - username: {}", ip, username);
        return username;
    }

    @Operation(
        summary = "Request password reset",
        description = "Send password reset email to the specified email address. Generates a secure reset token. Public endpoint - no authentication required.",
        security = {}
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200",
            description = "Password reset email sent successfully",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = MessageResponse.class)
            )
        ),
        @ApiResponse(
            responseCode = "500",
            description = "Internal server error - Failed to send email",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = MessageResponse.class)
            )
        )
    })
    @PostMapping("/public/forgot-password")
    public ResponseEntity<?> forgotPassword(
        @Parameter(description = "Email address for password reset", required = true)
        @Valid @RequestBody ForgotPasswordRequest request, 
        @Parameter(hidden = true) HttpServletRequest httpRequest) {
        String ip = httpRequest.getRemoteAddr();
        logger.info("Password reset requested for email: {}", request.getEmail());
        
        try {
            userService.generatePasswordResetToken(request.getEmail());
            auditLogger.logPasswordResetRequest(request.getEmail(), ip);
            logger.info("Password reset email sent successfully to: {}", request.getEmail());
            return ResponseEntity
                    .ok(new MessageResponse("Password reset email sent!"));
        } catch (Exception e) {
            logger.error("Failed to send password reset email to {}: {}", request.getEmail(), e.getMessage(), e);
            e.printStackTrace();
            System.out.println("Email error: " + e.getMessage());
            return ResponseEntity
                    .status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new MessageResponse("Error sending password reset email: " + e.getMessage()));
        }
    }

    @Operation(
        summary = "Reset password",
        description = "Reset user password using the token received via email. Public endpoint - no authentication required.",
        security = {}
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200",
            description = "Password reset successfully",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = MessageResponse.class)
            )
        ),
        @ApiResponse(
            responseCode = "400",
            description = "Bad request - Invalid or expired token, or password validation failed",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = MessageResponse.class)
            )
        )
    })
    @PostMapping("/public/reset-password")
    public ResponseEntity<?> resetPassword(
        @Parameter(description = "Password reset request with token and new password", required = true)
        @Valid @RequestBody ResetPasswordRequest request, 
        @Parameter(hidden = true) HttpServletRequest httpRequest) {
        String ip = httpRequest.getRemoteAddr();
        logger.info("Password reset attempt with token from IP: {}", ip);
        
        try {
            userService.resetPassword(request.getToken(), request.getNewPassword());
            logger.info("Password reset completed successfully from IP: {}", ip);
            return ResponseEntity.ok(new MessageResponse("Password reset successfully!"));
        } catch (RuntimeException e) {
            logger.error("Password reset failed from IP {}: {}", ip, e.getMessage(), e);
            return ResponseEntity
                    .status(HttpStatus.BAD_REQUEST)
                    .body(new MessageResponse(e.getMessage()));
        }
    }

    @PostMapping("/enable-2fa")
    public ResponseEntity<?> enable2FA(HttpServletRequest request) {
        String ip = request.getRemoteAddr();
        logger.info("2FA enable request from IP: {}", ip);
        
        try {
            Long userId = Long.valueOf(authUtil.loggedInUserId());
            GoogleAuthenticatorKey secret = userService.generate2FASecret(userId);
            String qrCodeUrl = totpService.getQrCodeUrl(secret,
                    userService.getUserById(userId).getUserName());

            logger.info("2FA enabled for userId: {} from IP: {}", userId, ip);
            return ResponseEntity.ok(new MessageResponse(qrCodeUrl));
        } catch (RuntimeException e) {
            logger.error("Failed to enable 2FA from IP {}: {}", ip, e.getMessage(), e);
            return ResponseEntity
                    .status(HttpStatus.BAD_REQUEST)
                    .body(new MessageResponse(e.getMessage()));
        }
    }

    @PostMapping("/disable-2fa")
    public ResponseEntity<?> disable2FA(HttpServletRequest request) {
        String ip = request.getRemoteAddr();
        logger.info("2FA disable request from IP: {}", ip);
        
        try {
            Long userId = Long.valueOf(authUtil.loggedInUserId());
            userService.disable2FA(userId);
            logger.info("2FA disabled for userId: {} from IP: {}", userId, ip);
            return ResponseEntity.ok(new MessageResponse("2FA disabled successfully!"));
        } catch (RuntimeException e) {
            logger.error("Failed to disable 2FA from IP {}: {}", ip, e.getMessage(), e);
            return ResponseEntity
                    .status(HttpStatus.BAD_REQUEST)
                    .body(new MessageResponse(e.getMessage()));
        }
    }

    @PostMapping("/verify-2fa")
    public ResponseEntity<?> verify2FA(@Valid @RequestBody Verify2FARequest request, HttpServletRequest httpRequest) {
        String ip = httpRequest.getRemoteAddr();
        logger.info("2FA verification attempt from IP: {}", ip);
        
        try {
            Long userId = Long.valueOf(authUtil.loggedInUserId());
            boolean isValid = userService.validate2FACode(userId, request.getCode());

            if (isValid) {
                userService.enable2FA(userId);
                logger.info("2FA verified successfully for userId: {} from IP: {}", userId, ip);
                return ResponseEntity.ok(new MessageResponse("2FA Verified successfully!"));
            } else {
                logger.warn("Invalid 2FA code for userId: {} from IP: {}", userId, ip);
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid 2FA code!");
            }
        } catch (RuntimeException e) {
            logger.error("2FA verification failed from IP {}: {}", ip, e.getMessage(), e);
            return ResponseEntity
                    .status(HttpStatus.BAD_REQUEST)
                    .body(new MessageResponse(e.getMessage()));
        }
    }

    @GetMapping("/user/2fa-status")
    public ResponseEntity<?> get2FAStatus(@AuthenticationPrincipal UserDetails userDetails, HttpServletRequest request) {
        String username = userDetails != null ? userDetails.getUsername() : "unknown";
        String ip = request.getRemoteAddr();
        logger.debug("2FA status check for user: {} from IP: {}", username, ip);
        
        try {
            User user = authUtil.loggedInUser();
            if (user != null) {
                logger.debug("2FA status for user {}: {}", username, user.isTwoFactorEnabled());
                return ResponseEntity.ok().body(Map.of("is2FAEnabled", user.isTwoFactorEnabled() ));
            } else {
                logger.warn("User not found for 2FA status check: {}", username);
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body("User not found!");
            }
        } catch (RuntimeException e) {
            logger.error("Failed to get 2FA status for user {}: {}", username, e.getMessage(), e);
            return ResponseEntity
                    .status(HttpStatus.BAD_REQUEST)
                    .body(new MessageResponse(e.getMessage()));
        }
    }


    @PostMapping("/public/verify-2fa-login")
    public ResponseEntity<?> verify2FALogin(@Valid @RequestBody Verify2FALoginRequest request, HttpServletRequest httpRequest) {
        String ip = httpRequest.getRemoteAddr();
        logger.info("2FA login verification attempt");
        
        try {
            String username = jwtUtils.getUserNameFromJwtToken(request.getToken());
            User user = userService.findByUsername(username);
            boolean isValid = userService.validate2FACode(user.getUserId(), request.getCode());

            if (isValid) {
                auditLogger.logLoginSuccess(username, ip);
                logger.info("2FA login verified successfully for user: {}", username);
                return ResponseEntity.ok(new MessageResponse("2FA Verified successfully!"));
            } else {
                auditLogger.logLoginFailure(username, ip, "Invalid 2FA code");
                logger.warn("Invalid 2FA code during login for user: {}", username);
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid 2FA code!");
            }
        } catch (RuntimeException e) {
            logger.error("2FA login verification failed: {}", e.getMessage());
            return ResponseEntity
                    .status(HttpStatus.BAD_REQUEST)
                    .body(new MessageResponse(e.getMessage()));
        }
    }

    private void addRefreshTokenCookie(HttpServletResponse response, String refreshToken) {
        ResponseCookie cookie = ResponseCookie.from("refreshToken", refreshToken)
                .httpOnly(true)
                .secure(true)
                .path("/api/auth")
                .maxAge(refreshExpirationMs / 1000)
                .sameSite("Strict")
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    private void clearRefreshTokenCookie(HttpServletResponse response) {
        ResponseCookie cookie = ResponseCookie.from("refreshToken", "")
                .httpOnly(true)
                .secure(true)
                .path("/api/auth")
                .maxAge(0)
                .sameSite("Strict")
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    private String extractRefreshTokenFromCookie(HttpServletRequest request) {
        if (request.getCookies() == null) return null;
        return Arrays.stream(request.getCookies())
                .filter(c -> "refreshToken".equals(c.getName()))
                .map(Cookie::getValue)
                .findFirst()
                .orElse(null);
    }

    private String extractAccessTokenFromHeader(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (StringUtils.hasText(header) && header.startsWith("Bearer ")) {
            return header.substring(7);
        }
        return null;
    }
}
