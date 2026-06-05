package com.microservices.app.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CareTeamAssignmentRequest {

    @NotNull(message = "Clinician ID is required")
    private Long clinicianId;

    @NotBlank(message = "Role is required")
    private String role;

    @NotBlank(message = "Reason is required")
    private String reason;
}
