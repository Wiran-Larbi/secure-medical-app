package com.microservices.app.controllers;

import com.microservices.app.dtos.*;
import com.microservices.app.models.EmergencyAccess;
import com.microservices.app.models.MedicalRecord;
import com.microservices.app.services.MedicalRecordService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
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

@RestController
@RequestMapping("/api/patients/{mrn}/record")
@RequiredArgsConstructor
@Slf4j
@Validated
@Tag(name = "Medical Records", description = "Medical record management including status updates, archival, and emergency access")
@SecurityRequirement(name = "bearerAuth")
public class MedicalRecordController {

    private final MedicalRecordService medicalRecordService;

    @Operation(
            summary = "Get medical record header",
            description = "Retrieve medical record header information. PHI access - should be audit logged."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Medical record retrieved successfully",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = MedicalRecordResponse.class))
            ),
            @ApiResponse(responseCode = "401", description = "Unauthorized - authentication required"),
            @ApiResponse(responseCode = "403", description = "Forbidden - insufficient permissions"),
            @ApiResponse(responseCode = "404", description = "Medical record not found")
    })
    @GetMapping
    public ResponseEntity<MedicalRecordResponse> getMedicalRecord(
            @Parameter(description = "Patient Medical Record Number", example = "MRN-2024-001", required = true)
            @PathVariable String mrn) {
        log.info("Getting medical record for MRN: {}", mrn);

        MedicalRecord record = medicalRecordService.getMedicalRecordByMrn(mrn)
                .orElseThrow(() -> new IllegalArgumentException("Medical record not found for MRN: " + mrn));

        MedicalRecordResponse response = new MedicalRecordResponse(
                record.getMrn(),
                record.getStatus(),
                record.getOpenedAt(),
                record.getLastUpdatedAt(),
                record.isArchived()
        );

        log.debug("Medical record retrieved for MRN: {}, status: {}, archived: {}", 
                mrn, record.getStatus(), record.isArchived());
        return ResponseEntity.ok(response);
    }

    @Operation(
            summary = "Update medical record status",
            description = "Update medical record status. Status transitions must be valid."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Medical record status updated successfully",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = MedicalRecordResponse.class))
            ),
            @ApiResponse(responseCode = "400", description = "Invalid status transition or request data"),
            @ApiResponse(responseCode = "401", description = "Unauthorized - authentication required"),
            @ApiResponse(responseCode = "403", description = "Forbidden - insufficient permissions"),
            @ApiResponse(responseCode = "404", description = "Medical record not found")
    })
    @PatchMapping("/status")
    public ResponseEntity<MedicalRecordResponse> updateRecordStatus(
            @Parameter(description = "Patient Medical Record Number", example = "MRN-2024-001", required = true)
            @PathVariable String mrn,
            @Valid @RequestBody MedicalRecordStatusUpdateRequest request) {
        
        log.info("Updating medical record status for MRN: {}, new status: {}, reason: {}", 
                mrn, request.getStatus(), request.getReason());

        MedicalRecord updatedRecord = medicalRecordService.updateRecordStatus(
                mrn, 
                request.getStatus(), 
                request.getReason()
        );

        MedicalRecordResponse response = new MedicalRecordResponse(
                updatedRecord.getMrn(),
                updatedRecord.getStatus(),
                updatedRecord.getOpenedAt(),
                updatedRecord.getLastUpdatedAt(),
                updatedRecord.isArchived()
        );

        log.info("Medical record status updated successfully for MRN: {}, new status: {}", 
                mrn, updatedRecord.getStatus());
        return ResponseEntity.ok(response);
    }

    @Operation(
            summary = "Archive medical record",
            description = "Archive a medical record. Archived records become read-only."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Medical record archived successfully",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = MedicalRecordResponse.class))
            ),
            @ApiResponse(responseCode = "400", description = "Invalid request data or record already archived"),
            @ApiResponse(responseCode = "401", description = "Unauthorized - authentication required"),
            @ApiResponse(responseCode = "403", description = "Forbidden - insufficient permissions"),
            @ApiResponse(responseCode = "404", description = "Medical record not found")
    })
    @PatchMapping("/archive")
    public ResponseEntity<MedicalRecordResponse> archiveRecord(
            @Parameter(description = "Patient Medical Record Number", example = "MRN-2024-001", required = true)
            @PathVariable String mrn,
            @Valid @RequestBody MedicalRecordArchiveRequest request) {
        
        log.info("Archiving medical record for MRN: {}, reason: {}", mrn, request.getReason());

        MedicalRecord archivedRecord = medicalRecordService.archiveRecord(mrn, request.getReason());

        MedicalRecordResponse response = new MedicalRecordResponse(
                archivedRecord.getMrn(),
                archivedRecord.getStatus(),
                archivedRecord.getOpenedAt(),
                archivedRecord.getLastUpdatedAt(),
                archivedRecord.isArchived()
        );

        log.info("Medical record archived successfully for MRN: {}", mrn);
        return ResponseEntity.ok(response);
    }

    @Operation(
            summary = "Record emergency access",
            description = "Record emergency access to a patient's medical record. Used when normal consent/care-team rules cannot be satisfied in an emergency. Strongly audit logged."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "201",
                    description = "Emergency access recorded successfully",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = EmergencyAccessResponse.class))
            ),
            @ApiResponse(responseCode = "400", description = "Invalid request data"),
            @ApiResponse(responseCode = "401", description = "Unauthorized - authentication required"),
            @ApiResponse(responseCode = "403", description = "Forbidden - insufficient permissions"),
            @ApiResponse(responseCode = "404", description = "Medical record not found")
    })
    @PostMapping("/emergency-access")
    public ResponseEntity<EmergencyAccessResponse> recordEmergencyAccess(
            @Parameter(description = "Patient Medical Record Number", example = "MRN-2024-001", required = true)
            @PathVariable String mrn,
            @Valid @RequestBody EmergencyAccessRequest request) {
        
        log.warn("EMERGENCY ACCESS requested for MRN: {}, reason: {}", mrn, request.getReason());

        // TODO: Get actual user from security context
        // For now, using a placeholder - should be replaced with actual authenticated user
        String accessedBy = "SYSTEM"; // Replace with SecurityContextHolder.getContext().getAuthentication().getName()

        EmergencyAccess emergencyAccess = medicalRecordService.recordEmergencyAccess(
                mrn, 
                request.getReason(), 
                accessedBy
        );

        EmergencyAccessResponse response = new EmergencyAccessResponse(
                emergencyAccess.getId(),
                emergencyAccess.getMrn(),
                emergencyAccess.getReason(),
                emergencyAccess.getCreatedAt()
        );

        log.warn("EMERGENCY ACCESS recorded: ID={}, MRN={}, accessedBy={}", 
                emergencyAccess.getId(), mrn, accessedBy);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}
