package com.microservices.app.dtos;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class LabResultCorrectionRequest {

    @NotBlank(message = "Result value is required")
    private String resultValue;

    @NotBlank(message = "Unit is required")
    private String unit;

    private String referenceRange;

    @NotBlank(message = "Correction reason is required")
    private String correctionReason;
}
