package com.microservices.app.controllers;

import com.microservices.app.dtos.PrescriptionRequest;
import com.microservices.app.dtos.PrescriptionRenewalRequest;
import com.microservices.app.dtos.PrescriptionResponse;
import com.microservices.app.dtos.PrescriptionStatusUpdateRequest;
import com.microservices.app.models.Clinician;
import com.microservices.app.models.Prescription;
import com.microservices.app.models.PrescriptionStatus;
import com.microservices.app.repositories.ClinicianRepository;
import com.microservices.app.services.PrescriptionService;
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
@RequestMapping("/api/patients/{mrn}/prescriptions")
@RequiredArgsConstructor
@Slf4j
@Validated
@Tag(name = "Prescriptions", description = "Prescription issuing, renewal, and status management")
@SecurityRequirement(name = "bearerAuth")
public class PrescriptionController {

    private final PrescriptionService prescriptionService;
    private final ClinicianRepository clinicianRepository;

    @Operation(
            summary = "Issue prescription",
            description = "Issue a new prescription for a patient. Medical record must not be archived. Clinician must be allowed to prescribe."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "201",
                    description = "Prescription issued successfully",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = PrescriptionResponse.class))
            ),
            @ApiResponse(responseCode = "400", description = "Invalid request data or medical record archived"),
            @ApiResponse(responseCode = "401", description = "Unauthorized - authentication required"),
            @ApiResponse(responseCode = "403", description = "Forbidden - insufficient permissions or clinician not allowed to prescribe"),
            @ApiResponse(responseCode = "404", description = "Patient or clinician not found")
    })
    @PostMapping
    public ResponseEntity<PrescriptionResponse> issuePrescription(
            @Parameter(description = "Patient Medical Record Number", example = "MRN-2024-001", required = true)
            @PathVariable String mrn,
            @Valid @RequestBody PrescriptionRequest request) {
        
        log.info("Issuing prescription for MRN: {}, medication: {}, clinician ID: {}", 
                mrn, request.getMedicationName(), request.getClinicianId());

        // Create prescription entity from DTO
        Prescription prescription = new Prescription();
        prescription.setMedicationName(request.getMedicationName());
        prescription.setDosage(request.getDosage());
        prescription.setFrequency(request.getFrequency());
        prescription.setInstructions(request.getInstructions());
        prescription.setStartDate(request.getStartDate());
        prescription.setEndDate(request.getEndDate());
        prescription.setClinician(getClinician(request.getClinicianId()));

        // Issue prescription
        Prescription savedPrescription = prescriptionService.issuePrescription(mrn, prescription);

        // Build response
        PrescriptionResponse response = toResponse(savedPrescription);

        log.info("Prescription issued successfully: ID={}, MRN={}, medication: {}", 
                savedPrescription.getId(), mrn, savedPrescription.getMedicationName());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @Operation(
            summary = "List prescriptions",
            description = "Retrieve all prescriptions for a patient with optional status filter"
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Prescriptions retrieved successfully",
                    content = @Content(
                            mediaType = "application/json",
                            array = @ArraySchema(schema = @Schema(implementation = PrescriptionResponse.class))
                    )
            ),
            @ApiResponse(responseCode = "401", description = "Unauthorized - authentication required"),
            @ApiResponse(responseCode = "403", description = "Forbidden - insufficient permissions"),
            @ApiResponse(responseCode = "404", description = "Patient not found")
    })
    @GetMapping
    public ResponseEntity<List<PrescriptionResponse>> listPrescriptions(
            @Parameter(description = "Patient Medical Record Number", example = "MRN-2024-001", required = true)
            @PathVariable String mrn,
            @Parameter(description = "Filter by prescription status")
            @RequestParam(required = false) PrescriptionStatus status) {
        
        log.info("Listing prescriptions for MRN: {}, status filter: {}", mrn, status);

        List<Prescription> prescriptions;

        // Apply status filter if specified
        if (status != null) {
            prescriptions = prescriptionService.listPrescriptionsByStatus(mrn, status);
        } else {
            prescriptions = prescriptionService.listPrescriptions(mrn);
        }

        // Convert to response DTOs
        List<PrescriptionResponse> response = prescriptions.stream()
                .map(this::toResponse)
                .collect(Collectors.toList());

        log.debug("Found {} prescriptions for MRN: {}", response.size(), mrn);
        return ResponseEntity.ok(response);
    }

    @Operation(
            summary = "Get prescription details",
            description = "Retrieve a specific prescription by ID"
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Prescription retrieved successfully",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = PrescriptionResponse.class))
            ),
            @ApiResponse(responseCode = "401", description = "Unauthorized - authentication required"),
            @ApiResponse(responseCode = "403", description = "Forbidden - insufficient permissions"),
            @ApiResponse(responseCode = "404", description = "Patient or prescription not found")
    })
    @GetMapping("/{id}")
    public ResponseEntity<PrescriptionResponse> getPrescription(
            @Parameter(description = "Patient Medical Record Number", example = "MRN-2024-001", required = true)
            @PathVariable String mrn,
            @Parameter(description = "Prescription ID", example = "1", required = true)
            @PathVariable Long id) {
        
        log.info("Getting prescription ID={} for MRN: {}", id, mrn);

        Prescription prescription = prescriptionService.getPrescriptionById(mrn, id)
                .orElseThrow(() -> new IllegalArgumentException("Prescription not found with ID: " + id));

        PrescriptionResponse response = toResponse(prescription);

        return ResponseEntity.ok(response);
    }

    @Operation(
            summary = "Update prescription status",
            description = "Update prescription status. Valid status transitions must be enforced. Prescription is never deleted."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Prescription status updated successfully",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = PrescriptionResponse.class))
            ),
            @ApiResponse(responseCode = "400", description = "Invalid status transition or request data"),
            @ApiResponse(responseCode = "401", description = "Unauthorized - authentication required"),
            @ApiResponse(responseCode = "403", description = "Forbidden - insufficient permissions"),
            @ApiResponse(responseCode = "404", description = "Patient or prescription not found")
    })
    @PutMapping("/{id}/status")
    public ResponseEntity<PrescriptionResponse> updatePrescriptionStatus(
            @Parameter(description = "Patient Medical Record Number", example = "MRN-2024-001", required = true)
            @PathVariable String mrn,
            @Parameter(description = "Prescription ID", example = "1", required = true)
            @PathVariable Long id,
            @Valid @RequestBody PrescriptionStatusUpdateRequest request) {
        
        log.info("Updating prescription status: ID={}, MRN={}, new status: {}, reason: {}", 
                id, mrn, request.getStatus(), request.getReason());

        // Update prescription status
        Prescription updatedPrescription = prescriptionService.updatePrescriptionStatus(
                mrn,
                id,
                request.getStatus(),
                request.getReason()
        );

        // Build response
        PrescriptionResponse response = toResponse(updatedPrescription);

        log.info("Prescription status updated successfully: ID={}, MRN={}, new status: {}", 
                id, mrn, updatedPrescription.getStatus());
        return ResponseEntity.ok(response);
    }

    @Operation(
            summary = "Renew prescription",
            description = "Renew a prescription. Creates a new prescription linked to the original. Clinician must be allowed to prescribe."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "201",
                    description = "Prescription renewed successfully",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = PrescriptionResponse.class))
            ),
            @ApiResponse(responseCode = "400", description = "Invalid request data or original prescription cannot be renewed"),
            @ApiResponse(responseCode = "401", description = "Unauthorized - authentication required"),
            @ApiResponse(responseCode = "403", description = "Forbidden - insufficient permissions or clinician not allowed to prescribe"),
            @ApiResponse(responseCode = "404", description = "Patient, prescription, or clinician not found")
    })
    @PostMapping("/{id}/renew")
    public ResponseEntity<PrescriptionResponse> renewPrescription(
            @Parameter(description = "Patient Medical Record Number", example = "MRN-2024-001", required = true)
            @PathVariable String mrn,
            @Parameter(description = "Prescription ID to renew", example = "1", required = true)
            @PathVariable Long id,
            @Valid @RequestBody PrescriptionRenewalRequest request) {
        
        log.info("Renewing prescription ID={} for MRN: {}, clinician ID: {}", 
                id, mrn, request.getClinicianId());

        // Create renewed prescription entity from DTO
        Prescription renewedPrescription = new Prescription();
        renewedPrescription.setStartDate(request.getStartDate());
        renewedPrescription.setEndDate(request.getEndDate());
        renewedPrescription.setInstructions(request.getInstructions());
        renewedPrescription.setClinician(getClinician(request.getClinicianId()));
        // Medication, dosage, and frequency are copied from the original by the service.

        // Renew prescription
        Prescription savedPrescription = prescriptionService.renewPrescription(mrn, id, renewedPrescription);

        // Build response
        PrescriptionResponse response = toResponse(savedPrescription);

        log.info("Prescription renewed successfully: new ID={}, original ID={}, MRN={}", 
                savedPrescription.getId(), id, mrn);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    private Clinician getClinician(Long clinicianId) {
        return clinicianRepository.findById(clinicianId)
                .orElseThrow(() -> new IllegalArgumentException("Clinician not found with ID: " + clinicianId));
    }

    private PrescriptionResponse toResponse(Prescription prescription) {
        return new PrescriptionResponse(
                prescription.getId(),
                prescription.getMedicationName(),
                prescription.getDosage(),
                prescription.getFrequency(),
                prescription.getInstructions(),
                prescription.getStartDate(),
                prescription.getEndDate(),
                prescription.getStatus(),
                prescription.getClinician().getClinicianId(),
                prescription.getRenewedFromPrescription() != null
                        ? prescription.getRenewedFromPrescription().getId()
                        : null
        );
    }
}
