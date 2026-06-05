package com.microservices.app.dtos;

import com.microservices.app.models.ClinicianType;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ClinicianResponse {

    private Long id;
    private String firstName;
    private String lastName;
    private ClinicianType type;
    private String licenseNumber;
    private String specialty;
    private String department;
}
