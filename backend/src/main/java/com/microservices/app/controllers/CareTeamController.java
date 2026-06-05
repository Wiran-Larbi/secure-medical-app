package com.microservices.app.controllers;

import com.microservices.app.dtos.CareTeamAssignmentRequest;
import com.microservices.app.dtos.CareTeamAssignmentResponse;
import com.microservices.app.dtos.CareTeamDeactivationRequest;
import com.microservices.app.models.CareTeamAssignment;
import com.microservices.app.services.CareTeamService;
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
@RequestMapping("/api/patients/{mrn}/care-team")
@RequiredArgsConstructor
@Slf4j
@Validated
@Tag(name = "Care Team", description = "Care team assignment management - clinician-patient relationships")
@SecurityRequirement(name = "bearerAuth")
public class CareTeamController {

    private final CareTeamService careTeamService;

    @Operation(
        summary = "Assign clinician to patient care team",
        description = "Assign a clinician to a patient's care team with a specific role. A clinician should not be assigned twice as an active member with the same role."
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "201",
            description = "Clinician assigned successfully",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = CareTeamAssignmentResponse.class)
            )
        ),
        @ApiResponse(
            responseCode = "400",
            description = "Bad request - Invalid MRN, clinician ID, or duplicate assignment"
        ),
        @ApiResponse(
            responseCode = "401",
            description = "Unauthorized - Invalid or missing JWT token"
        ),
        @ApiResponse(
            responseCode = "404",
            description = "Patient or clinician not found"
        )
    })
    @PostMapping
    public ResponseEntity<CareTeamAssignmentResponse> assignClinicianToPatient(
            @Parameter(description = "Patient Medical Record Number", required = true, example = "MRN-2024-00001234")
            @PathVariable String mrn,
            @Parameter(description = "Care team assignment details", required = true)
            @Valid @RequestBody CareTeamAssignmentRequest request) {
        
        log.info("Assigning clinician ID={} to patient MRN={}, role: {}", 
                request.getClinicianId(), mrn, request.getRole());

        // Assign clinician to patient
        CareTeamAssignment assignment = careTeamService.assignClinicianToPatient(
                mrn,
                request.getClinicianId(),
                request.getRole(),
                request.getReason()
        );

        // Build response with clinician name
        String clinicianName = assignment.getClinician().getFirstName() + " " + 
                               assignment.getClinician().getLastName();

        CareTeamAssignmentResponse response = new CareTeamAssignmentResponse(
                assignment.getAssignmentId(),
                assignment.getPatient().getMrn(),
                assignment.getClinician().getClinicianId(),
                clinicianName,
                assignment.getRole(),
                assignment.getStatus(),
                assignment.getAssignedAt(),
                assignment.getDeactivatedAt()
        );

        log.info("Care team assignment created: ID={}, MRN={}, clinician ID={}", 
                assignment.getAssignmentId(), mrn, request.getClinicianId());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @Operation(
        summary = "List patient care team",
        description = "List all care team members for a patient. Shows both active and inactive assignments."
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200",
            description = "Care team retrieved successfully",
            content = @Content(
                mediaType = "application/json",
                array = @ArraySchema(schema = @Schema(implementation = CareTeamAssignmentResponse.class))
            )
        ),
        @ApiResponse(
            responseCode = "401",
            description = "Unauthorized - Invalid or missing JWT token"
        ),
        @ApiResponse(
            responseCode = "404",
            description = "Patient not found"
        )
    })
    @GetMapping
    public ResponseEntity<List<CareTeamAssignmentResponse>> listPatientCareTeam(
            @Parameter(description = "Patient Medical Record Number", required = true, example = "MRN-2024-00001234")
            @PathVariable String mrn) {
        
        log.info("Listing care team for patient MRN: {}", mrn);

        List<CareTeamAssignment> assignments = careTeamService.listPatientCareTeam(mrn);

        // Convert to response DTOs
        List<CareTeamAssignmentResponse> response = assignments.stream()
                .map(assignment -> {
                    String clinicianName = assignment.getClinician().getFirstName() + " " + 
                                          assignment.getClinician().getLastName();
                    
                    return new CareTeamAssignmentResponse(
                            assignment.getAssignmentId(),
                            assignment.getPatient().getMrn(),
                            assignment.getClinician().getClinicianId(),
                            clinicianName,
                            assignment.getRole(),
                            assignment.getStatus(),
                            assignment.getAssignedAt(),
                            assignment.getDeactivatedAt()
                    );
                })
                .collect(Collectors.toList());

        log.debug("Found {} care team assignments for MRN: {}", response.size(), mrn);
        return ResponseEntity.ok(response);
    }

    @Operation(
        summary = "Deactivate care team assignment",
        description = "Deactivate a care team assignment. Assignment is not deleted; it is deactivated with a timestamp and reason."
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200",
            description = "Assignment deactivated successfully",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = CareTeamAssignmentResponse.class)
            )
        ),
        @ApiResponse(
            responseCode = "400",
            description = "Bad request - Assignment already deactivated or invalid data"
        ),
        @ApiResponse(
            responseCode = "401",
            description = "Unauthorized - Invalid or missing JWT token"
        ),
        @ApiResponse(
            responseCode = "404",
            description = "Patient or assignment not found"
        )
    })
    @PatchMapping("/{id}/deactivate")
    public ResponseEntity<CareTeamAssignmentResponse> deactivateAssignment(
            @Parameter(description = "Patient Medical Record Number", required = true, example = "MRN-2024-00001234")
            @PathVariable String mrn,
            @Parameter(description = "Care team assignment ID", required = true, example = "1")
            @PathVariable Long id,
            @Parameter(description = "Deactivation details", required = true)
            @Valid @RequestBody CareTeamDeactivationRequest request) {
        
        log.info("Deactivating care team assignment ID={} for MRN: {}, reason: {}", 
                id, mrn, request.getReason());

        // Deactivate assignment
        CareTeamAssignment deactivatedAssignment = careTeamService.deactivateAssignment(
                mrn,
                id,
                request.getReason()
        );

        // Build response
        String clinicianName = deactivatedAssignment.getClinician().getFirstName() + " " + 
                               deactivatedAssignment.getClinician().getLastName();

        CareTeamAssignmentResponse response = new CareTeamAssignmentResponse(
                deactivatedAssignment.getAssignmentId(),
                deactivatedAssignment.getPatient().getMrn(),
                deactivatedAssignment.getClinician().getClinicianId(),
                clinicianName,
                deactivatedAssignment.getRole(),
                deactivatedAssignment.getStatus(),
                deactivatedAssignment.getAssignedAt(),
                deactivatedAssignment.getDeactivatedAt()
        );

        log.info("Care team assignment deactivated: ID={}, MRN={}", id, mrn);
        return ResponseEntity.ok(response);
    }
}
