package com.microservices.app.dtos;

import com.microservices.app.models.ClinicianType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ClinicianRequest {

    @NotBlank(message = "First name is required")
    private String firstName;

    @NotBlank(message = "Last name is required")
    private String lastName;

    @NotNull(message = "Clinician type is required")
    private ClinicianType type;

    @NotBlank(message = "License number is required")
    private String licenseNumber;

    private String specialty;
    private String department;
}
