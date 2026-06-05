package com.microservices.app.security.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UpdateRoleRequest {
    
    @NotNull(message = "User ID is required")
    @Min(value = 1, message = "User ID must be greater than 0")
    private Long userId;
    
    @NotBlank(message = "Role name is required")
    @Pattern(regexp = "^(ROLE_USER|ROLE_ADMIN)$", message = "Role name must be either ROLE_USER or ROLE_ADMIN")
    private String roleName;
}
