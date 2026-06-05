package com.microservices.app.dtos;

import com.microservices.app.models.DiagnosisType;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DiagnosisResponse {

    private Long id;
    private String icdCode;
    private String description;
    private DiagnosisType type;
    private LocalDate diagnosedOn;
    private boolean active;
    private Long clinicianId;
}
