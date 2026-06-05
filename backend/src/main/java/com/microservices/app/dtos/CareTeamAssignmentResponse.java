package com.microservices.app.dtos;

import com.microservices.app.models.CareTeamStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CareTeamAssignmentResponse {

    private Long id;
    private String mrn;
    private Long clinicianId;
    private String clinicianName;
    private String role;
    private CareTeamStatus status;
    private Instant assignedAt;
    private Instant deactivatedAt;
}
