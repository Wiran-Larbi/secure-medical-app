package com.microservices.app.controllers;

import com.microservices.app.dtos.DiagnosisRequest;
import com.microservices.app.dtos.DiagnosisResponse;
import com.microservices.app.dtos.DiagnosisUpdateRequest;
import com.microservices.app.models.Diagnosis;
import com.microservices.app.services.DiagnosisService;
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
@RequestMapping("/api/patients/{mrn}/diagnoses")
@RequiredArgsConstructor
@Slf4j
@Validated
@Tag(name = "Diagnoses", description = "Diagnosis management with medical record integrity checks")
@SecurityRequirement(name = "bearerAuth")
public class DiagnosisController {

    private final DiagnosisService diagnosisService;

    @Operation(
            summary = "Add new diagnosis",
            description = "Add a new diagnosis to a patient's medical record. Medical record must not be archived. Clinician should be active on the patient's care team."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "201",
                    description = "Diagnosis added successfully",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = DiagnosisResponse.class))
            ),
            @ApiResponse(responseCode = "400", description = "Invalid request data or medical record archived"),
            @ApiResponse(responseCode = "401", description = "Unauthorized - authentication required"),
            @ApiResponse(responseCode = "403", description = "Forbidden - insufficient permissions"),
            @ApiResponse(responseCode = "404", description = "Patient or clinician not found")
    })
    @PostMapping
    public ResponseEntity<DiagnosisResponse> addDiagnosis(
            @Parameter(description = "Patient Medical Record Number", example = "MRN-2024-001", required = true)
            @PathVariable String mrn,
            @Valid @RequestBody DiagnosisRequest request) {
        
        log.info("Adding diagnosis for MRN: {}, ICD code: {}, clinician ID: {}", 
                mrn, request.getIcdCode(), request.getClinicianId());

        // Create diagnosis entity from DTO
        Diagnosis diagnosis = new Diagnosis();
        diagnosis.setIcdCode(request.getIcdCode());
        diagnosis.setDescription(request.getDescription());
        diagnosis.setType(request.getType());
        diagnosis.setDiagnosedOn(request.getDiagnosedOn());
        diagnosis.setActive(request.isActive());
        // Clinician will be set by service

        // Add diagnosis
        Diagnosis savedDiagnosis = diagnosisService.addDiagnosis(mrn, diagnosis);

        // Build response
        DiagnosisResponse response = new DiagnosisResponse(
                savedDiagnosis.getId(),
                savedDiagnosis.getIcdCode(),
                savedDiagnosis.getDescription(),
                savedDiagnosis.getType(),
                savedDiagnosis.getDiagnosedOn(),
                savedDiagnosis.isActive(),
                savedDiagnosis.getClinician().getClinicianId()
        );

        log.info("Diagnosis added successfully: ID={}, MRN={}, ICD code: {}", 
                savedDiagnosis.getId(), mrn, savedDiagnosis.getIcdCode());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @Operation(
            summary = "List patient diagnoses",
            description = "Retrieve all diagnoses for a patient with optional active status filter"
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Diagnoses retrieved successfully",
                    content = @Content(
                            mediaType = "application/json",
                            array = @ArraySchema(schema = @Schema(implementation = DiagnosisResponse.class))
                    )
            ),
            @ApiResponse(responseCode = "401", description = "Unauthorized - authentication required"),
            @ApiResponse(responseCode = "403", description = "Forbidden - insufficient permissions"),
            @ApiResponse(responseCode = "404", description = "Patient not found")
    })
    @GetMapping
    public ResponseEntity<List<DiagnosisResponse>> listDiagnoses(
            @Parameter(description = "Patient Medical Record Number", example = "MRN-2024-001", required = true)
            @PathVariable String mrn,
            @Parameter(description = "Filter by active status (true = only active diagnoses)", example = "true")
            @RequestParam(required = false) Boolean active) {
        
        log.info("Listing diagnoses for MRN: {}, active filter: {}", mrn, active);

        List<Diagnosis> diagnoses;

        // Apply active filter if specified
        if (Boolean.TRUE.equals(active)) {
            diagnoses = diagnosisService.listActiveDiagnoses(mrn);
        } else {
            diagnoses = diagnosisService.listDiagnoses(mrn);
        }

        // Convert to response DTOs
        List<DiagnosisResponse> response = diagnoses.stream()
                .map(diagnosis -> new DiagnosisResponse(
                        diagnosis.getId(),
                        diagnosis.getIcdCode(),
                        diagnosis.getDescription(),
                        diagnosis.getType(),
                        diagnosis.getDiagnosedOn(),
                        diagnosis.isActive(),
                        diagnosis.getClinician().getClinicianId()
                ))
                .collect(Collectors.toList());

        log.debug("Found {} diagnoses for MRN: {}", response.size(), mrn);
        return ResponseEntity.ok(response);
    }

    @Operation(
            summary = "Update diagnosis",
            description = "Update a diagnosis. Medical record must not be archived. Typically used to mark a diagnosis as inactive or update details."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Diagnosis updated successfully",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = DiagnosisResponse.class))
            ),
            @ApiResponse(responseCode = "400", description = "Invalid request data or medical record archived"),
            @ApiResponse(responseCode = "401", description = "Unauthorized - authentication required"),
            @ApiResponse(responseCode = "403", description = "Forbidden - insufficient permissions"),
            @ApiResponse(responseCode = "404", description = "Patient or diagnosis not found")
    })
    @PutMapping("/{id}")
    public ResponseEntity<DiagnosisResponse> updateDiagnosis(
            @Parameter(description = "Patient Medical Record Number", example = "MRN-2024-001", required = true)
            @PathVariable String mrn,
            @Parameter(description = "Diagnosis ID to update", example = "1", required = true)
            @PathVariable Long id,
            @Valid @RequestBody DiagnosisUpdateRequest request) {
        
        log.info("Updating diagnosis ID={} for MRN: {}, active: {}", id, mrn, request.isActive());

        // Create diagnosis entity with updated fields
        Diagnosis updatedDiagnosis = new Diagnosis();
        updatedDiagnosis.setIcdCode(request.getIcdCode());
        updatedDiagnosis.setDescription(request.getDescription());
        updatedDiagnosis.setType(request.getType());
        updatedDiagnosis.setDiagnosedOn(request.getDiagnosedOn());
        updatedDiagnosis.setActive(request.isActive());
        updatedDiagnosis.setResolutionReason(request.getResolutionReason());

        // Update diagnosis
        Diagnosis savedDiagnosis = diagnosisService.updateDiagnosis(mrn, id, updatedDiagnosis);

        // Build response
        DiagnosisResponse response = new DiagnosisResponse(
                savedDiagnosis.getId(),
                savedDiagnosis.getIcdCode(),
                savedDiagnosis.getDescription(),
                savedDiagnosis.getType(),
                savedDiagnosis.getDiagnosedOn(),
                savedDiagnosis.isActive(),
                savedDiagnosis.getClinician().getClinicianId()
        );

        log.info("Diagnosis updated successfully: ID={}, MRN={}, active: {}", 
                id, mrn, savedDiagnosis.isActive());
        return ResponseEntity.ok(response);
    }
}
