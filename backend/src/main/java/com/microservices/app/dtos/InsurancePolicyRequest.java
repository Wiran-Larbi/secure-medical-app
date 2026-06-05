package com.microservices.app.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class InsurancePolicyRequest {

    @NotBlank(message = "Provider name is required")
    private String providerName;

    @NotBlank(message = "Policy number is required")
    private String policyNumber;

    private String groupNumber;

    @NotNull(message = "Valid until date is required")
    private LocalDate validUntil;

    private boolean primary;
}
