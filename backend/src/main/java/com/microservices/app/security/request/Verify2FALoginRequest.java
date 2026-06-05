package com.microservices.app.security.request;

import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class Verify2FALoginRequest {
    
    @NotNull(message = "2FA code is required")
    @Min(value = 100000, message = "2FA code must be a 6-digit number")
    @Max(value = 999999, message = "2FA code must be a 6-digit number")
    private Integer code;
    
    @NotBlank(message = "Token is required")
    @Size(min = 10, max = 1000, message = "Token must be between 10 and 1000 characters")
    private String token;
}
