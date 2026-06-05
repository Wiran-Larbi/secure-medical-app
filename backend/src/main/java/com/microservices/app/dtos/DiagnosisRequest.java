package com.microservices.app.dtos;

import com.microservices.app.models.DiagnosisType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DiagnosisRequest {

    @NotBlank(message = "ICD code is required")
    private String icdCode;

    @NotBlank(message = "Description is required")
    private String description;

    @NotNull(message = "Diagnosis type is required")
    private DiagnosisType type;

    @NotNull(message = "Diagnosed on date is required")
    private LocalDate diagnosedOn;

    private boolean active = true;

    @NotNull(message = "Clinician ID is required")
    private Long clinicianId;
}
