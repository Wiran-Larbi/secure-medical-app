package com.microservices.app.dtos;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class EmergencyContactResponse {

    private Long id;
    private String name;
    private String relationship;
    private String phone;
}
