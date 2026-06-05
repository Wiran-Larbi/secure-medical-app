package com.microservices.app.dtos;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class EmergencyAccessResponse {

    private Long id;
    private String mrn;
    private String reason;
    private Instant createdAt;
}
