package com.microservices.app.dtos;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class InsurancePolicyResponse {

    private Long id;
    private String providerName;
    private String policyNumber;
    private String groupNumber;
    private LocalDate validUntil;
    private boolean primary;
}
