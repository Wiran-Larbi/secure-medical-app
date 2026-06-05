package com.microservices.app.dtos;

import com.microservices.app.models.RecordStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class MedicalRecordResponse {

    private String mrn;
    private RecordStatus status;
    private Instant openedAt;
    private Instant lastUpdatedAt;
    private boolean archived;
}
