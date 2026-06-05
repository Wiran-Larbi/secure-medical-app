package com.microservices.app.controllers;

import com.microservices.app.dtos.UserDTO;
import com.microservices.app.logging.SecurityAuditLogger;
import com.microservices.app.models.Role;
import com.microservices.app.models.User;
import com.microservices.app.repositories.RoleRepository;
import com.microservices.app.security.request.UpdateRoleRequest;
import com.microservices.app.security.request.UpdateAccountStatusRequest;
import com.microservices.app.security.request.UpdatePasswordRequest;
import com.microservices.app.services.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
@Validated
@Tag(name = "Admin", description = "Administrative operations for user management (requires ADMIN role)")
@SecurityRequirement(name = "bearerAuth")
//@PreAuthorize("hasRole('ROLE_ADMIN')")
public class AdminController {

    private static final Logger logger = LoggerFactory.getLogger(AdminController.class);

    @Autowired
    private SecurityAuditLogger auditLogger;

    @Autowired
    UserService userService;

    @Operation(
        summary = "Get all users",
        description = "Retrieve a list of all registered users in the system. Requires ADMIN role."
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200",
            description = "Users retrieved successfully",
            content = @Content(
                mediaType = "application/json",
                array = @ArraySchema(schema = @Schema(implementation = User.class))
            )
        ),
        @ApiResponse(
            responseCode = "401",
            description = "Unauthorized - Invalid or missing JWT token"
        ),
        @ApiResponse(
            responseCode = "403",
            description = "Forbidden - User does not have ADMIN role"
        )
    })
    @GetMapping("/users/get")
    public ResponseEntity<List<User>> getAllUsers(
        @Parameter(hidden = true) @AuthenticationPrincipal UserDetails userDetails, 
        @Parameter(hidden = true) HttpServletRequest request) {
        String adminUsername = userDetails != null ? userDetails.getUsername() : "unknown";
        String ip = request.getRemoteAddr();
        logger.info("Admin {} retrieving all users from IP: {}", adminUsername, ip);
        
        try {
            List<User> users = userService.getAllUsers();
            logger.info("Successfully retrieved {} users by admin: {}", users.size(), adminUsername);
            return new ResponseEntity<>(users, HttpStatus.OK);
        } catch (Exception e) {
            logger.error("Failed to retrieve users for admin {}: {}", adminUsername, e.getMessage(), e);
            throw e;
        }
    }

    @Operation(
        summary = "Update user role",
        description = "Change a user's role (e.g., from USER to ADMIN). Requires ADMIN role."
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200",
            description = "User role updated successfully",
            content = @Content(mediaType = "text/plain", schema = @Schema(implementation = String.class))
        ),
        @ApiResponse(
            responseCode = "400",
            description = "Bad request - Invalid user ID or role name"
        ),
        @ApiResponse(
            responseCode = "401",
            description = "Unauthorized - Invalid or missing JWT token"
        ),
        @ApiResponse(
            responseCode = "403",
            description = "Forbidden - User does not have ADMIN role"
        ),
        @ApiResponse(
            responseCode = "404",
            description = "User not found"
        )
    })
    @PutMapping("/role/update")
    public ResponseEntity<String> updateUserRole(
        @Parameter(description = "User role update request", required = true)
        @Valid @RequestBody UpdateRoleRequest request, 
        @Parameter(hidden = true) @AuthenticationPrincipal UserDetails userDetails,
        @Parameter(hidden = true) HttpServletRequest httpRequest) {
        String adminUsername = userDetails != null ? userDetails.getUsername() : "unknown";
        String ip = httpRequest.getRemoteAddr();
        logger.info("Admin {} updating role for userId: {} to role: {} from IP: {}", 
                    adminUsername, request.getUserId(), request.getRoleName(), ip);
        
        try {
            userService.updateUserRole(request.getUserId(), request.getRoleName());
            logger.info("Successfully updated role for userId: {} to {} by admin: {}", 
                        request.getUserId(), request.getRoleName(), adminUsername);
            return ResponseEntity.ok("User role updated");
        } catch (Exception e) {
            logger.error("Failed to update role for userId: {} by admin {}: {}", 
                        request.getUserId(), adminUsername, e.getMessage(), e);
            throw e;
        }
    }

    @Operation(
        summary = "Get user by ID",
        description = "Retrieve detailed information about a specific user. Requires ADMIN role."
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200",
            description = "User retrieved successfully",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = UserDTO.class)
            )
        ),
        @ApiResponse(
            responseCode = "401",
            description = "Unauthorized - Invalid or missing JWT token"
        ),
        @ApiResponse(
            responseCode = "403",
            description = "Forbidden - User does not have ADMIN role"
        ),
        @ApiResponse(
            responseCode = "404",
            description = "User not found"
        )
    })
    @GetMapping("/user/{id}")
    public ResponseEntity<UserDTO> getUser(
        @Parameter(description = "User ID", required = true, example = "1")
        @PathVariable Long id, 
        @Parameter(hidden = true) @AuthenticationPrincipal UserDetails userDetails,
        @Parameter(hidden = true) HttpServletRequest request) {
        String adminUsername = userDetails != null ? userDetails.getUsername() : "unknown";
        String ip = request.getRemoteAddr();
        logger.info("Admin {} retrieving user with ID: {} from IP: {}", adminUsername, id, ip);
        
        try {
            UserDTO user = userService.getUserById(id);
            logger.info("Successfully retrieved user {} (ID: {}) by admin: {}", user.getUserName(), id, adminUsername);
            return new ResponseEntity<>(user, HttpStatus.OK);
        } catch (Exception e) {
            logger.error("Failed to retrieve user with ID: {} by admin {}: {}", id, adminUsername, e.getMessage(), e);
            throw e;
        }
    }

    @Operation(
        summary = "Update account lock status",
        description = "Lock or unlock a user account. Locked accounts cannot authenticate. Requires ADMIN role."
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200",
            description = "Account lock status updated successfully",
            content = @Content(mediaType = "text/plain", schema = @Schema(implementation = String.class))
        ),
        @ApiResponse(
            responseCode = "400",
            description = "Bad request - Invalid user ID or status"
        ),
        @ApiResponse(
            responseCode = "401",
            description = "Unauthorized - Invalid or missing JWT token"
        ),
        @ApiResponse(
            responseCode = "403",
            description = "Forbidden - User does not have ADMIN role"
        ),
        @ApiResponse(
            responseCode = "404",
            description = "User not found"
        )
    })
    @PutMapping("/update-lock-status")
    public ResponseEntity<String> updateAccountLockStatus(
        @Parameter(description = "Account lock status update request", required = true)
        @Valid @RequestBody UpdateAccountStatusRequest request,
        @Parameter(hidden = true) @AuthenticationPrincipal UserDetails userDetails,
        @Parameter(hidden = true) HttpServletRequest httpRequest) {
        String adminUsername = userDetails != null ? userDetails.getUsername() : "unknown";
        String ip = httpRequest.getRemoteAddr();
        logger.info("Admin {} updating lock status for userId: {} to {} from IP: {}", 
                    adminUsername, request.getUserId(), request.getStatus(), ip);
        
        try {
            userService.updateAccountLockStatus(request.getUserId(), request.getStatus());
            logger.warn("Account lock status changed for userId: {} to {} by admin: {}", 
                        request.getUserId(), request.getStatus(), adminUsername);
            return ResponseEntity.ok("Account lock status updated");
        } catch (Exception e) {
            logger.error("Failed to update lock status for userId: {} by admin {}: {}", 
                        request.getUserId(), adminUsername, e.getMessage(), e);
            throw e;
        }
    }

    @Operation(
        summary = "Get all roles",
        description = "Retrieve a list of all available roles in the system. Requires ADMIN role."
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200",
            description = "Roles retrieved successfully",
            content = @Content(
                mediaType = "application/json",
                array = @ArraySchema(schema = @Schema(implementation = Role.class))
            )
        ),
        @ApiResponse(
            responseCode = "401",
            description = "Unauthorized - Invalid or missing JWT token"
        ),
        @ApiResponse(
            responseCode = "403",
            description = "Forbidden - User does not have ADMIN role"
        )
    })
    @GetMapping("/roles")
    public List<Role> getAllRoles(
        @Parameter(hidden = true) @AuthenticationPrincipal UserDetails userDetails, 
        @Parameter(hidden = true) HttpServletRequest request) {
        String adminUsername = userDetails != null ? userDetails.getUsername() : "unknown";
        String ip = request.getRemoteAddr();
        logger.debug("Admin {} retrieving all roles from IP: {}", adminUsername, ip);
        
        try {
            List<Role> roles = userService.getAllRoles();
            logger.debug("Successfully retrieved {} roles by admin: {}", roles.size(), adminUsername);
            return roles;
        } catch (Exception e) {
            logger.error("Failed to retrieve roles for admin {}: {}", adminUsername, e.getMessage(), e);
            throw e;
        }
    }

    @Operation(
        summary = "Update account expiry status",
        description = "Set whether a user account is expired. Expired accounts cannot authenticate. Requires ADMIN role."
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200",
            description = "Account expiry status updated successfully",
            content = @Content(mediaType = "text/plain", schema = @Schema(implementation = String.class))
        ),
        @ApiResponse(
            responseCode = "400",
            description = "Bad request - Invalid user ID or status"
        ),
        @ApiResponse(
            responseCode = "401",
            description = "Unauthorized - Invalid or missing JWT token"
        ),
        @ApiResponse(
            responseCode = "403",
            description = "Forbidden - User does not have ADMIN role"
        ),
        @ApiResponse(
            responseCode = "404",
            description = "User not found"
        )
    })
    @PutMapping("/update-expiry-status")
    public ResponseEntity<String> updateAccountExpiryStatus(
        @Parameter(description = "Account expiry status update request", required = true)
        @Valid @RequestBody UpdateAccountStatusRequest request,
        @Parameter(hidden = true) @AuthenticationPrincipal UserDetails userDetails,
        @Parameter(hidden = true) HttpServletRequest httpRequest) {
        String adminUsername = userDetails != null ? userDetails.getUsername() : "unknown";
        String ip = httpRequest.getRemoteAddr();
        logger.info("Admin {} updating expiry status for userId: {} to {} from IP: {}", 
                    adminUsername, request.getUserId(), request.getStatus(), ip);
        
        try {
            userService.updateAccountExpiryStatus(request.getUserId(), request.getStatus());
            logger.warn("Account expiry status changed for userId: {} to {} by admin: {}", 
                        request.getUserId(), request.getStatus(), adminUsername);
            return ResponseEntity.ok("Account expiry status updated");
        } catch (Exception e) {
            logger.error("Failed to update expiry status for userId: {} by admin {}: {}", 
                        request.getUserId(), adminUsername, e.getMessage(), e);
            throw e;
        }
    }

    @Operation(
        summary = "Update account enabled status",
        description = "Enable or disable a user account. Disabled accounts cannot authenticate. Requires ADMIN role."
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200",
            description = "Account enabled status updated successfully",
            content = @Content(mediaType = "text/plain", schema = @Schema(implementation = String.class))
        ),
        @ApiResponse(
            responseCode = "400",
            description = "Bad request - Invalid user ID or status"
        ),
        @ApiResponse(
            responseCode = "401",
            description = "Unauthorized - Invalid or missing JWT token"
        ),
        @ApiResponse(
            responseCode = "403",
            description = "Forbidden - User does not have ADMIN role"
        ),
        @ApiResponse(
            responseCode = "404",
            description = "User not found"
        )
    })
    @PutMapping("/update-enabled-status")
    public ResponseEntity<String> updateAccontEnabledStatus(
        @Parameter(description = "Account enabled status update request", required = true)
        @Valid @RequestBody UpdateAccountStatusRequest request,
        @Parameter(hidden = true) @AuthenticationPrincipal UserDetails userDetails,
        @Parameter(hidden = true) HttpServletRequest httpRequest) {
        String adminUsername = userDetails != null ? userDetails.getUsername() : "unknown";
        String ip = httpRequest.getRemoteAddr();
        logger.info("Admin {} updating enabled status for userId: {} to {} from IP: {}", 
                    adminUsername, request.getUserId(), request.getStatus(), ip);
        
        try {
            userService.updateAccountEnabledStatus(request.getUserId(), request.getStatus());
            logger.warn("Account enabled status changed for userId: {} to {} by admin: {}", 
                        request.getUserId(), request.getStatus(), adminUsername);
            return ResponseEntity.ok("Account enabled status updated");
        } catch (Exception e) {
            logger.error("Failed to update enabled status for userId: {} by admin {}: {}", 
                        request.getUserId(), adminUsername, e.getMessage(), e);
            throw e;
        }
    }

    @Operation(
        summary = "Update credentials expiry status",
        description = "Set whether a user's credentials (password) are expired. Users with expired credentials must reset their password. Requires ADMIN role."
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200",
            description = "Credentials expiry status updated successfully",
            content = @Content(mediaType = "text/plain", schema = @Schema(implementation = String.class))
        ),
        @ApiResponse(
            responseCode = "400",
            description = "Bad request - Invalid user ID or status"
        ),
        @ApiResponse(
            responseCode = "401",
            description = "Unauthorized - Invalid or missing JWT token"
        ),
        @ApiResponse(
            responseCode = "403",
            description = "Forbidden - User does not have ADMIN role"
        ),
        @ApiResponse(
            responseCode = "404",
            description = "User not found"
        )
    })
    @PutMapping("/update-credentials-expiry-status")
    public ResponseEntity<String> updateCredentialsExpiryStatus(
        @Parameter(description = "Credentials expiry status update request", required = true)
        @Valid @RequestBody UpdateAccountStatusRequest request,
        @Parameter(hidden = true) @AuthenticationPrincipal UserDetails userDetails,
        @Parameter(hidden = true) HttpServletRequest httpRequest) {
        String adminUsername = userDetails != null ? userDetails.getUsername() : "unknown";
        String ip = httpRequest.getRemoteAddr();
        logger.info("Admin {} updating credentials expiry status for userId: {} to {} from IP: {}", 
                    adminUsername, request.getUserId(), request.getStatus(), ip);
        
        try {
            userService.updateCredentialsExpiryStatus(request.getUserId(), request.getStatus());
            logger.warn("Credentials expiry status changed for userId: {} to {} by admin: {}", 
                        request.getUserId(), request.getStatus(), adminUsername);
            return ResponseEntity.ok("Account credentials expiry status updated");
        } catch (Exception e) {
            logger.error("Failed to update credentials expiry status for userId: {} by admin {}: {}", 
                        request.getUserId(), adminUsername, e.getMessage(), e);
            throw e;
        }
    }

    @Operation(
        summary = "Update user password",
        description = "Administratively reset a user's password. Requires ADMIN role."
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200",
            description = "Password updated successfully",
            content = @Content(mediaType = "text/plain", schema = @Schema(implementation = String.class))
        ),
        @ApiResponse(
            responseCode = "400",
            description = "Bad request - Invalid user ID or password does not meet requirements"
        ),
        @ApiResponse(
            responseCode = "401",
            description = "Unauthorized - Invalid or missing JWT token"
        ),
        @ApiResponse(
            responseCode = "403",
            description = "Forbidden - User does not have ADMIN role"
        ),
        @ApiResponse(
            responseCode = "404",
            description = "User not found"
        )
    })
    @PutMapping("/update-password")
    public ResponseEntity<String> updatePassword(
        @Parameter(description = "Password update request", required = true)
        @Valid @RequestBody UpdatePasswordRequest request,
        @Parameter(hidden = true) @AuthenticationPrincipal UserDetails userDetails,
        @Parameter(hidden = true) HttpServletRequest httpRequest) {
        String adminUsername = userDetails != null ? userDetails.getUsername() : "unknown";
        String ip = httpRequest.getRemoteAddr();
        logger.info("Admin {} updating password for userId: {} from IP: {}", adminUsername, request.getUserId(), ip);
        
        try {
            userService.updatePassword(request.getUserId(), request.getPassword());
            logger.warn("Password changed for userId: {} by admin: {}", request.getUserId(), adminUsername);
            return ResponseEntity.ok("Password updated");
        } catch (RuntimeException e) {
            logger.error("Failed to update password for userId: {} by admin {}: {}", 
                        request.getUserId(), adminUsername, e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        }
    }
}
