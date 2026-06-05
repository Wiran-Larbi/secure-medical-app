package com.microservices.app.dtos;

import com.microservices.app.models.BloodType;
import com.microservices.app.models.Gender;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * Response for POST /api/patients (administrative patient registration).
 * Includes the auto-created medical record.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PatientRegistrationResponse {

    private String mrn;
    private String firstName;
    private String lastName;
    private LocalDate dateOfBirth;
    private Gender gender;
    private BloodType bloodType;
    private String phone;
    private String address;
    private MedicalRecordResponse medicalRecord;
}
