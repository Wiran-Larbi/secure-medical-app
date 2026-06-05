package com.microservices.app.controllers;

import com.microservices.app.dtos.ConsentRequest;
import com.microservices.app.dtos.ConsentResponse;
import com.microservices.app.dtos.ConsentRevocationRequest;
import com.microservices.app.models.Consent;
import com.microservices.app.models.ConsentType;
import com.microservices.app.services.ConsentService;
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
@RequestMapping("/api/patients/{mrn}/consents")
@RequiredArgsConstructor
@Slf4j
@Validated
@Tag(name = "Consents", description = "Consent management with append-only pattern for HIPAA compliance")
@SecurityRequirement(name = "bearerAuth")
public class ConsentController {

    private final ConsentService consentService;

    @Operation(
            summary = "Record new consent",
            description = "Record a new consent (granted or declined) for a patient. Consent records are append-only for HIPAA compliance."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "201",
                    description = "Consent recorded successfully",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ConsentResponse.class))
            ),
            @ApiResponse(responseCode = "400", description = "Invalid request data"),
            @ApiResponse(responseCode = "401", description = "Unauthorized - authentication required"),
            @ApiResponse(responseCode = "403", description = "Forbidden - insufficient permissions"),
            @ApiResponse(responseCode = "404", description = "Patient not found")
    })
    @PostMapping
    public ResponseEntity<ConsentResponse> recordConsent(
            @Parameter(description = "Patient Medical Record Number", example = "MRN-2024-001", required = true)
            @PathVariable String mrn,
            @Valid @RequestBody ConsentRequest request) {
        
        log.info("Recording consent for MRN: {}, type: {}, granted: {}", 
                mrn, request.getType(), request.isGranted());

        // Create consent entity from DTO
        Consent consent = new Consent();
        consent.setType(request.getType());
        consent.setGranted(request.isGranted());
        consent.setWitness(request.getWitness());

        // Record consent
        Consent savedConsent = consentService.recordConsent(mrn, consent);

        // Build response
        ConsentResponse response = new ConsentResponse(
                savedConsent.getConsentId(),
                savedConsent.getType(),
                savedConsent.isGranted(),
                savedConsent.getGrantedAt(),
                savedConsent.getRevokedAt(),
                savedConsent.getWitness()
        );

        log.info("Consent recorded successfully: ID={}, MRN={}", savedConsent.getConsentId(), mrn);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @Operation(
            summary = "List patient consents",
            description = "Retrieve all consents for a patient with optional filters for active status and consent type"
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Consents retrieved successfully",
                    content = @Content(
                            mediaType = "application/json",
                            array = @ArraySchema(schema = @Schema(implementation = ConsentResponse.class))
                    )
            ),
            @ApiResponse(responseCode = "401", description = "Unauthorized - authentication required"),
            @ApiResponse(responseCode = "403", description = "Forbidden - insufficient permissions"),
            @ApiResponse(responseCode = "404", description = "Patient not found")
    })
    @GetMapping
    public ResponseEntity<List<ConsentResponse>> listConsents(
            @Parameter(description = "Patient Medical Record Number", example = "MRN-2024-001", required = true)
            @PathVariable String mrn,
            @Parameter(description = "Filter by active status (true = only active consents)", example = "true")
            @RequestParam(required = false) Boolean active,
            @Parameter(description = "Filter by consent type")
            @RequestParam(required = false) ConsentType type) {
        
        log.info("Listing consents for MRN: {}, active: {}, type: {}", mrn, active, type);

        List<Consent> consents;

        // Apply filters based on query parameters
        if (Boolean.TRUE.equals(active) && type != null) {
            // Active consents of specific type
            consents = consentService.listActiveConsentsByType(mrn, type);
        } else if (Boolean.TRUE.equals(active)) {
            // All active consents
            consents = consentService.listActiveConsents(mrn);
        } else if (type != null) {
            // All consents of specific type
            consents = consentService.listConsentsByType(mrn, type);
        } else {
            // All consents
            consents = consentService.listConsents(mrn);
        }

        // Convert to response DTOs
        List<ConsentResponse> response = consents.stream()
                .map(consent -> new ConsentResponse(
                        consent.getConsentId(),
                        consent.getType(),
                        consent.isGranted(),
                        consent.getGrantedAt(),
                        consent.getRevokedAt(),
                        consent.getWitness()
                ))
                .collect(Collectors.toList());

        log.debug("Found {} consents for MRN: {}", response.size(), mrn);
        return ResponseEntity.ok(response);
    }

    @Operation(
            summary = "Revoke consent",
            description = "Revoke a previously granted consent. Sets revokedAt timestamp; does not delete the consent record (append-only pattern)."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Consent revoked successfully",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ConsentResponse.class))
            ),
            @ApiResponse(responseCode = "400", description = "Invalid request data or consent already revoked"),
            @ApiResponse(responseCode = "401", description = "Unauthorized - authentication required"),
            @ApiResponse(responseCode = "403", description = "Forbidden - insufficient permissions"),
            @ApiResponse(responseCode = "404", description = "Patient or consent not found")
    })
    @PutMapping("/{id}/revoke")
    public ResponseEntity<ConsentResponse> revokeConsent(
            @Parameter(description = "Patient Medical Record Number", example = "MRN-2024-001", required = true)
            @PathVariable String mrn,
            @Parameter(description = "Consent ID to revoke", example = "1", required = true)
            @PathVariable Long id,
            @Valid @RequestBody ConsentRevocationRequest request) {
        
        log.info("Revoking consent ID={} for MRN: {}, reason: {}", 
                id, mrn, request.getRevocationReason());

        // Revoke consent
        Consent revokedConsent = consentService.revokeConsent(mrn, id, request.getRevocationReason());

        // Build response
        ConsentResponse response = new ConsentResponse(
                revokedConsent.getConsentId(),
                revokedConsent.getType(),
                revokedConsent.isGranted(),
                revokedConsent.getGrantedAt(),
                revokedConsent.getRevokedAt(),
                revokedConsent.getWitness()
        );

        log.info("Consent revoked successfully: ID={}, MRN={}", id, mrn);
        return ResponseEntity.ok(response);
    }
}
