package com.microservices.app.dtos;


import com.microservices.app.models.Role;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;


@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserDTO {
    
    private Long userId;
    
    @NotBlank(message = "Username is required")
    @Size(min = 3, max = 20, message = "Username must be between 3 and 20 characters")
    @Pattern(regexp = "^[a-zA-Z0-9_-]+$", message = "Username can only contain letters, numbers, underscores and hyphens")
    private String userName;
    
    @NotBlank(message = "Email is required")
    @Email(message = "Email should be valid")
    @Size(max = 50, message = "Email must not exceed 50 characters")
    private String email;
    
    private boolean accountNonLocked;
    private boolean accountNonExpired;
    private boolean credentialsNonExpired;
    private boolean enabled;
    
    @Future(message = "Credentials expiry date must be in the future")
    private LocalDate credentialsExpiryDate;
    
    @Future(message = "Account expiry date must be in the future")
    private LocalDate accountExpiryDate;
    
    @Size(max = 255, message = "Two factor secret must not exceed 255 characters")
    private String twoFactorSecret;
    
    private boolean isTwoFactorEnabled;
    
    @NotBlank(message = "Sign up method is required")
    @Pattern(regexp = "^(email|google|github)$", message = "Sign up method must be email, google, or github")
    private String signUpMethod;
    
    @NotNull(message = "Role is required")
    private Role role;
    
    @PastOrPresent(message = "Created date must be in the past or present")
    private LocalDateTime createdDate;
    
    @PastOrPresent(message = "Updated date must be in the past or present")
    private LocalDateTime updatedDate;
}
