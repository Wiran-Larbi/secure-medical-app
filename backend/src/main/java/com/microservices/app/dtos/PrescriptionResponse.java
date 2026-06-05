package com.microservices.app.dtos;

import com.microservices.app.models.PrescriptionStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PrescriptionResponse {

    private Long id;
    private String medicationName;
    private String dosage;
    private String frequency;
    private String instructions;
    private LocalDate startDate;
    private LocalDate endDate;
    private PrescriptionStatus status;
    private Long clinicianId;
    private Long renewedFromPrescriptionId;
}
