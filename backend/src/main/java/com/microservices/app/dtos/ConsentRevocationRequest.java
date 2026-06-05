package com.microservices.app.dtos;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ConsentRevocationRequest {

    @NotBlank(message = "Revocation reason is required")
    private String revocationReason;
}
