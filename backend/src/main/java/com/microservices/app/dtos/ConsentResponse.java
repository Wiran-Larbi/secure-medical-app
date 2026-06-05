package com.microservices.app.dtos;

import com.microservices.app.models.ConsentType;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ConsentResponse {

    private Long id;
    private ConsentType type;
    private boolean granted;
    private Instant grantedAt;
    private Instant revokedAt;
    private String witness;
}
