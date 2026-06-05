package com.microservices.app.controllers;

import com.microservices.app.dtos.ClinicianRequest;
import com.microservices.app.dtos.ClinicianResponse;
import com.microservices.app.models.Clinician;
import com.microservices.app.models.ClinicianType;
import com.microservices.app.services.ClinicianService;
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
@RequestMapping("/api/clinicians")
@RequiredArgsConstructor
@Slf4j
@Validated
@Tag(name = "Clinicians", description = "Clinician registration, profile management, and search operations")
@SecurityRequirement(name = "bearerAuth")
public class ClinicianController {

    private final ClinicianService clinicianService;

    @Operation(
        summary = "Register new clinician",
        description = "Register a new clinician. License number must be unique."
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "201",
            description = "Clinician registered successfully",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = ClinicianResponse.class)
            )
        ),
        @ApiResponse(
            responseCode = "400",
            description = "Bad request - Duplicate license number or validation failed"
        ),
        @ApiResponse(
            responseCode = "401",
            description = "Unauthorized - Invalid or missing JWT token"
        )
    })
    @PostMapping
    public ResponseEntity<ClinicianResponse> registerClinician(
            @Parameter(description = "Clinician registration details", required = true)
            @Valid @RequestBody ClinicianRequest request) {
        
        log.info("Registering new clinician: {} {}, license: {}", 
                request.getFirstName(), request.getLastName(), request.getLicenseNumber());

        // Create clinician entity from DTO
        Clinician clinician = new Clinician();
        clinician.setFirstName(request.getFirstName());
        clinician.setLastName(request.getLastName());
        clinician.setType(request.getType());
        clinician.setLicenseNumber(request.getLicenseNumber());
        clinician.setSpecialty(request.getSpecialty());
        clinician.setDepartment(request.getDepartment());

        // Register clinician
        Clinician savedClinician = clinicianService.registerClinician(clinician);

        // Build response
        ClinicianResponse response = new ClinicianResponse(
                savedClinician.getClinicianId(),
                savedClinician.getFirstName(),
                savedClinician.getLastName(),
                savedClinician.getType(),
                savedClinician.getLicenseNumber(),
                savedClinician.getSpecialty(),
                savedClinician.getDepartment()
        );

        log.info("Clinician registered successfully: ID={}, license={}", 
                savedClinician.getClinicianId(), savedClinician.getLicenseNumber());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @Operation(
        summary = "Get clinician by ID",
        description = "Retrieve clinician details by clinician ID."
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200",
            description = "Clinician retrieved successfully",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = ClinicianResponse.class)
            )
        ),
        @ApiResponse(
            responseCode = "401",
            description = "Unauthorized - Invalid or missing JWT token"
        ),
        @ApiResponse(
            responseCode = "404",
            description = "Clinician not found"
        )
    })
    @GetMapping("/{id}")
    public ResponseEntity<ClinicianResponse> getClinician(
            @Parameter(description = "Clinician ID", required = true, example = "1")
            @PathVariable Long id) {
        log.info("Getting clinician by ID: {}", id);

        Clinician clinician = clinicianService.getClinicianById(id)
                .orElseThrow(() -> new IllegalArgumentException("Clinician not found with ID: " + id));

        ClinicianResponse response = new ClinicianResponse(
                clinician.getClinicianId(),
                clinician.getFirstName(),
                clinician.getLastName(),
                clinician.getType(),
                clinician.getLicenseNumber(),
                clinician.getSpecialty(),
                clinician.getDepartment()
        );

        return ResponseEntity.ok(response);
    }

    @Operation(
        summary = "Update clinician profile",
        description = "Update clinician profile. License number uniqueness must be preserved."
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200",
            description = "Clinician updated successfully",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = ClinicianResponse.class)
            )
        ),
        @ApiResponse(
            responseCode = "400",
            description = "Bad request - Duplicate license number or validation failed"
        ),
        @ApiResponse(
            responseCode = "401",
            description = "Unauthorized - Invalid or missing JWT token"
        ),
        @ApiResponse(
            responseCode = "404",
            description = "Clinician not found"
        )
    })
    @PutMapping("/{id}")
    public ResponseEntity<ClinicianResponse> updateClinician(
            @Parameter(description = "Clinician ID", required = true, example = "1")
            @PathVariable Long id,
            @Parameter(description = "Updated clinician details", required = true)
            @Valid @RequestBody ClinicianRequest request) {
        
        log.info("Updating clinician ID={}: {} {}", id, request.getFirstName(), request.getLastName());

        // Create clinician entity with updated fields
        Clinician updatedClinician = new Clinician();
        updatedClinician.setFirstName(request.getFirstName());
        updatedClinician.setLastName(request.getLastName());
        updatedClinician.setType(request.getType());
        updatedClinician.setLicenseNumber(request.getLicenseNumber());
        updatedClinician.setSpecialty(request.getSpecialty());
        updatedClinician.setDepartment(request.getDepartment());

        // Update clinician
        Clinician savedClinician = clinicianService.updateClinician(id, updatedClinician);

        // Build response
        ClinicianResponse response = new ClinicianResponse(
                savedClinician.getClinicianId(),
                savedClinician.getFirstName(),
                savedClinician.getLastName(),
                savedClinician.getType(),
                savedClinician.getLicenseNumber(),
                savedClinician.getSpecialty(),
                savedClinician.getDepartment()
        );

        log.info("Clinician updated successfully: ID={}", id);
        return ResponseEntity.ok(response);
    }

    @Operation(
        summary = "Search clinicians",
        description = "Search clinicians with optional filters by specialty, department, or type."
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200",
            description = "Clinicians retrieved successfully",
            content = @Content(
                mediaType = "application/json",
                array = @ArraySchema(schema = @Schema(implementation = ClinicianResponse.class))
            )
        ),
        @ApiResponse(
            responseCode = "401",
            description = "Unauthorized - Invalid or missing JWT token"
        )
    })
    @GetMapping
    public ResponseEntity<List<ClinicianResponse>> searchClinicians(
            @Parameter(description = "Filter by specialty", example = "Cardiology")
            @RequestParam(required = false) String specialty,
            @Parameter(description = "Filter by department", example = "Emergency")
            @RequestParam(required = false) String department,
            @Parameter(description = "Filter by clinician type", example = "PHYSICIAN")
            @RequestParam(required = false) ClinicianType type) {
        
        log.info("Searching clinicians: specialty={}, department={}, type={}", 
                specialty, department, type);

        // Search clinicians with filters
        List<Clinician> clinicians = clinicianService.searchClinicians(specialty, department, type);

        // Convert to response DTOs
        List<ClinicianResponse> response = clinicians.stream()
                .map(clinician -> new ClinicianResponse(
                        clinician.getClinicianId(),
                        clinician.getFirstName(),
                        clinician.getLastName(),
                        clinician.getType(),
                        clinician.getLicenseNumber(),
                        clinician.getSpecialty(),
                        clinician.getDepartment()
                ))
                .collect(Collectors.toList());

        log.debug("Found {} clinicians matching search criteria", response.size());
        return ResponseEntity.ok(response);
    }
}
