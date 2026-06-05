package com.microservices.app.controllers;

import com.microservices.app.dtos.*;
import com.microservices.app.logging.SecurityAuditLogger;
import com.microservices.app.models.EmergencyContact;
import com.microservices.app.models.InsurancePolicy;
import com.microservices.app.models.Patient;
import com.microservices.app.services.PatientService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/patients")
@RequiredArgsConstructor
@Slf4j
@Validated
@Tag(name = "Patients", description = "Patient registration, demographics, emergency contacts, and insurance management")
@SecurityRequirement(name = "bearerAuth")
public class PatientController {

    private final PatientService patientService;
    private final SecurityAuditLogger auditLogger;

    @Operation(
            summary = "Register new patient",
            description = "Register a new patient with emergency contacts. Automatically creates a medical record."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "201",
                    description = "Patient registered successfully",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = PatientRegistrationResponse.class))
            ),
            @ApiResponse(responseCode = "400", description = "Invalid request data or MRN already exists"),
            @ApiResponse(responseCode = "401", description = "Unauthorized - authentication required"),
            @ApiResponse(responseCode = "403", description = "Forbidden - insufficient permissions")
    })
    @PostMapping
    public ResponseEntity<PatientRegistrationResponse> registerPatient(
            @Valid @RequestBody PatientRegistrationRequest request) {
        
        log.info("Registering new patient with MRN: {}", request.getMrn());

        Patient patient = new Patient();
        patient.setMrn(request.getMrn());
        patient.setFirstName(request.getFirstName());
        patient.setLastName(request.getLastName());
        patient.setDateOfBirth(request.getDateOfBirth());
        patient.setGender(request.getGender());
        patient.setBloodType(request.getBloodType());
        patient.setPhone(request.getPhone());
        patient.setAddress(request.getAddress());

        // Convert emergency contact DTOs to entities
        List<EmergencyContact> emergencyContacts = request.getEmergencyContacts().stream()
                .map(this::toEmergencyContact)
                .collect(Collectors.toList());

        // Register patient
        Patient savedPatient = patientService.registerPatient(patient, emergencyContacts);

        // Build response
        PatientRegistrationResponse response = new PatientRegistrationResponse(
                savedPatient.getMrn(),
                savedPatient.getFirstName(),
                savedPatient.getLastName(),
                savedPatient.getDateOfBirth(),
                savedPatient.getGender(),
                savedPatient.getBloodType(),
                savedPatient.getPhone(),
                savedPatient.getAddress(),
                new MedicalRecordResponse(
                        savedPatient.getMedicalRecord().getMrn(),
                        savedPatient.getMedicalRecord().getStatus(),
                        savedPatient.getMedicalRecord().getOpenedAt(),
                        savedPatient.getMedicalRecord().getLastUpdatedAt(),
                        savedPatient.getMedicalRecord().isArchived()
                )
        );

        log.info("Patient registered successfully: MRN={}", savedPatient.getMrn());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @Operation(
            summary = "Get patient profile",
            description = "Retrieve patient profile by MRN. PHI access - audit logged."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Patient profile retrieved successfully",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = PatientResponse.class))
            ),
            @ApiResponse(responseCode = "401", description = "Unauthorized - authentication required"),
            @ApiResponse(responseCode = "403", description = "Forbidden - insufficient permissions"),
            @ApiResponse(responseCode = "404", description = "Patient not found")
    })
    @GetMapping("/{mrn}")
    public ResponseEntity<PatientResponse> getPatient(
            @Parameter(description = "Patient Medical Record Number", example = "MRN-2024-001", required = true)
            @PathVariable String mrn) {
        log.info("Getting patient profile for MRN: {}", mrn);

        Patient patient = patientService.getPatientByMrn(mrn)
                .orElseThrow(() -> new IllegalArgumentException("Patient not found with MRN: " + mrn));
        auditLogger.logPatientProfileViewed(mrn);

        PatientResponse response = new PatientResponse(
                patient.getMrn(),
                patient.getFirstName(),
                patient.getLastName(),
                patient.getDateOfBirth(),
                patient.getGender(),
                patient.getBloodType(),
                patient.getPhone(),
                patient.getAddress()
        );

        return ResponseEntity.ok(response);
    }

    @Operation(
            summary = "Update patient demographics",
            description = "Update patient demographic information"
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Patient demographics updated successfully",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = PatientResponse.class))
            ),
            @ApiResponse(responseCode = "400", description = "Invalid request data"),
            @ApiResponse(responseCode = "401", description = "Unauthorized - authentication required"),
            @ApiResponse(responseCode = "403", description = "Forbidden - insufficient permissions"),
            @ApiResponse(responseCode = "404", description = "Patient not found")
    })
    @PutMapping("/{mrn}")
    public ResponseEntity<PatientResponse> updatePatient(
            @Parameter(description = "Patient Medical Record Number", example = "MRN-2024-001", required = true)
            @PathVariable String mrn,
            @Valid @RequestBody PatientProfileUpdateRequest request) {
        
        log.info("Updating patient demographics for MRN: {}", mrn);

        // Create patient entity with updated fields
        Patient updatedPatient = new Patient();
        updatedPatient.setFirstName(request.getFirstName());
        updatedPatient.setLastName(request.getLastName());
        updatedPatient.setDateOfBirth(request.getDateOfBirth());
        updatedPatient.setGender(request.getGender());
        updatedPatient.setBloodType(request.getBloodType());
        updatedPatient.setPhone(request.getPhone());
        updatedPatient.setAddress(request.getAddress());

        Patient savedPatient = patientService.updatePatientDemographics(mrn, updatedPatient);

        PatientResponse response = new PatientResponse(
                savedPatient.getMrn(),
                savedPatient.getFirstName(),
                savedPatient.getLastName(),
                savedPatient.getDateOfBirth(),
                savedPatient.getGender(),
                savedPatient.getBloodType(),
                savedPatient.getPhone(),
                savedPatient.getAddress()
        );

        return ResponseEntity.ok(response);
    }

    // ==================== Emergency Contacts ====================

    @Operation(
            summary = "List emergency contacts",
            description = "Retrieve all emergency contacts for a patient. PHI access - audit logged."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Emergency contacts retrieved successfully",
                    content = @Content(
                            mediaType = "application/json",
                            array = @ArraySchema(schema = @Schema(implementation = EmergencyContactResponse.class))
                    )
            ),
            @ApiResponse(responseCode = "401", description = "Unauthorized - authentication required"),
            @ApiResponse(responseCode = "403", description = "Forbidden - insufficient permissions"),
            @ApiResponse(responseCode = "404", description = "Patient not found")
    })
    @GetMapping("/{mrn}/emergency-contacts")
    public ResponseEntity<List<EmergencyContactResponse>> listEmergencyContacts(
            @Parameter(description = "Patient Medical Record Number", example = "MRN-2024-001", required = true)
            @PathVariable String mrn) {
        log.info("Listing emergency contacts for MRN: {}", mrn);

        List<EmergencyContact> contacts = patientService.listEmergencyContacts(mrn);
        auditLogger.logEmergencyContactsViewed(mrn);

        List<EmergencyContactResponse> response = contacts.stream()
                .map(contact -> new EmergencyContactResponse(
                        contact.getContactId(),
                        contact.getName(),
                        contact.getRelationship(),
                        contact.getPhone()
                ))
                .collect(Collectors.toList());

        return ResponseEntity.ok(response);
    }

    @Operation(
            summary = "Add emergency contact",
            description = "Add a new emergency contact for a patient"
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "201",
                    description = "Emergency contact added successfully",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = EmergencyContactResponse.class))
            ),
            @ApiResponse(responseCode = "400", description = "Invalid request data"),
            @ApiResponse(responseCode = "401", description = "Unauthorized - authentication required"),
            @ApiResponse(responseCode = "403", description = "Forbidden - insufficient permissions"),
            @ApiResponse(responseCode = "404", description = "Patient not found")
    })
    @PostMapping("/{mrn}/emergency-contacts")
    public ResponseEntity<EmergencyContactResponse> addEmergencyContact(
            @Parameter(description = "Patient Medical Record Number", example = "MRN-2024-001", required = true)
            @PathVariable String mrn,
            @Valid @RequestBody EmergencyContactRequest request) {
        
        log.info("Adding emergency contact for MRN: {}", mrn);

        EmergencyContact contact = toEmergencyContact(request);

        EmergencyContact savedContact = patientService.addEmergencyContact(mrn, contact);

        EmergencyContactResponse response = new EmergencyContactResponse(
                savedContact.getContactId(),
                savedContact.getName(),
                savedContact.getRelationship(),
                savedContact.getPhone()
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // ==================== Insurance Policies ====================

    @Operation(
            summary = "List insurance policies",
            description = "Retrieve all insurance policies for a patient. PHI access - audit logged."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Insurance policies retrieved successfully",
                    content = @Content(
                            mediaType = "application/json",
                            array = @ArraySchema(schema = @Schema(implementation = InsurancePolicyResponse.class))
                    )
            ),
            @ApiResponse(responseCode = "401", description = "Unauthorized - authentication required"),
            @ApiResponse(responseCode = "403", description = "Forbidden - insufficient permissions"),
            @ApiResponse(responseCode = "404", description = "Patient not found")
    })
    @GetMapping("/{mrn}/insurance")
    public ResponseEntity<List<InsurancePolicyResponse>> listInsurancePolicies(
            @Parameter(description = "Patient Medical Record Number", example = "MRN-2024-001", required = true)
            @PathVariable String mrn) {
        log.info("Listing insurance policies for MRN: {}", mrn);

        List<InsurancePolicy> policies = patientService.listInsurancePolicies(mrn);
        auditLogger.logInsurancePoliciesViewed(mrn);

        List<InsurancePolicyResponse> response = policies.stream()
                .map(policy -> new InsurancePolicyResponse(
                        policy.getId(),
                        policy.getProviderName(),
                        policy.getPolicyNumber(),
                        policy.getGroupNumber(),
                        policy.getValidUntil(),
                        policy.isPrimary()
                ))
                .collect(Collectors.toList());

        return ResponseEntity.ok(response);
    }

    @Operation(
            summary = "Add insurance policy",
            description = "Add a new insurance policy for a patient"
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "201",
                    description = "Insurance policy added successfully",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = InsurancePolicyResponse.class))
            ),
            @ApiResponse(responseCode = "400", description = "Invalid request data"),
            @ApiResponse(responseCode = "401", description = "Unauthorized - authentication required"),
            @ApiResponse(responseCode = "403", description = "Forbidden - insufficient permissions"),
            @ApiResponse(responseCode = "404", description = "Patient not found")
    })
    @PostMapping("/{mrn}/insurance")
    public ResponseEntity<InsurancePolicyResponse> addInsurancePolicy(
            @Parameter(description = "Patient Medical Record Number", example = "MRN-2024-001", required = true)
            @PathVariable String mrn,
            @Valid @RequestBody InsurancePolicyRequest request) {
        
        log.info("Adding insurance policy for MRN: {}", mrn);

        InsurancePolicy policy = toInsurancePolicy(request);

        InsurancePolicy savedPolicy = patientService.addInsurancePolicy(mrn, policy);

        InsurancePolicyResponse response = new InsurancePolicyResponse(
                savedPolicy.getId(),
                savedPolicy.getProviderName(),
                savedPolicy.getPolicyNumber(),
                savedPolicy.getGroupNumber(),
                savedPolicy.getValidUntil(),
                savedPolicy.isPrimary()
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @Operation(
            summary = "Update insurance policy",
            description = "Update an existing insurance policy for a patient"
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Insurance policy updated successfully",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = InsurancePolicyResponse.class))
            ),
            @ApiResponse(responseCode = "400", description = "Invalid request data"),
            @ApiResponse(responseCode = "401", description = "Unauthorized - authentication required"),
            @ApiResponse(responseCode = "403", description = "Forbidden - insufficient permissions"),
            @ApiResponse(responseCode = "404", description = "Patient or insurance policy not found")
    })
    @PutMapping("/{mrn}/insurance/{id}")
    public ResponseEntity<InsurancePolicyResponse> updateInsurancePolicy(
            @Parameter(description = "Patient Medical Record Number", example = "MRN-2024-001", required = true)
            @PathVariable String mrn,
            @Parameter(description = "Insurance policy ID", example = "1", required = true)
            @PathVariable Long id,
            @Valid @RequestBody InsurancePolicyRequest request) {
        
        log.info("Updating insurance policy ID={} for MRN: {}", id, mrn);

        InsurancePolicy policy = toInsurancePolicy(request);

        InsurancePolicy updatedPolicy = patientService.updateInsurancePolicy(mrn, id, policy);

        InsurancePolicyResponse response = new InsurancePolicyResponse(
                updatedPolicy.getId(),
                updatedPolicy.getProviderName(),
                updatedPolicy.getPolicyNumber(),
                updatedPolicy.getGroupNumber(),
                updatedPolicy.getValidUntil(),
                updatedPolicy.isPrimary()
        );

        return ResponseEntity.ok(response);
    }

    private EmergencyContact toEmergencyContact(EmergencyContactRequest request) {
        EmergencyContact contact = new EmergencyContact();
        contact.setName(request.getName());
        contact.setRelationship(request.getRelationship());
        contact.setPhone(request.getPhone());
        return contact;
    }

    private InsurancePolicy toInsurancePolicy(InsurancePolicyRequest request) {
        InsurancePolicy policy = new InsurancePolicy();
        policy.setProviderName(request.getProviderName());
        policy.setPolicyNumber(request.getPolicyNumber());
        policy.setGroupNumber(request.getGroupNumber());
        policy.setValidUntil(request.getValidUntil());
        policy.setPrimary(request.isPrimary());
        return policy;
    }
}
