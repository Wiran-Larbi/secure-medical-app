package com.microservices.app.controllers;

import com.microservices.app.dtos.*;
import com.microservices.app.models.Note;
import com.microservices.app.models.NoteStatus;
import com.microservices.app.models.NoteType;
import com.microservices.app.services.ClinicalNoteService;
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
@RequestMapping("/api/patients/{mrn}/notes")
@RequiredArgsConstructor
@Slf4j
@Validated
@Tag(name = "Clinical Notes", description = "Clinical note management with draft/sign/amend workflow and immutability rules")
@SecurityRequirement(name = "bearerAuth")
public class ClinicalNoteController {

    private final ClinicalNoteService clinicalNoteService;

    @Operation(
        summary = "Create draft clinical note",
        description = "Create a new draft clinical note. Medical record must not be archived. New notes start in DRAFT status."
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "201",
            description = "Draft note created successfully",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = NoteResponse.class)
            )
        ),
        @ApiResponse(
            responseCode = "400",
            description = "Bad request - Invalid data or medical record is archived"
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
    @PostMapping
    public ResponseEntity<NoteResponse> createDraftNote(
            @Parameter(description = "Patient Medical Record Number", required = true, example = "MRN-2024-00001234")
            @PathVariable String mrn,
            @Parameter(description = "Clinical note details", required = true)
            @Valid @RequestBody NoteRequest request) {
        
        log.info("Creating draft note for MRN: {}, type: {}, clinician ID: {}", 
                mrn, request.getType(), request.getClinicianId());

        // Create note entity from DTO
        Note note = new Note();
        note.setType(request.getType());
        note.setContent(request.getContent());
        // Clinician and appointment will be set by service

        // Create draft note
        Note savedNote = clinicalNoteService.createDraftNote(mrn, note);

        // Build response
        NoteResponse response = new NoteResponse(
                savedNote.getId(),
                savedNote.getType(),
                savedNote.getContent(),
                savedNote.getStatus(),
                savedNote.getCreatedAt(),
                savedNote.getSignedAt(),
                savedNote.getClinician().getClinicianId(),
                savedNote.getAppointment() != null ? savedNote.getAppointment().getId() : null,
                savedNote.getAmendsNote() != null ? savedNote.getAmendsNote().getId() : null
        );

        log.info("Draft note created successfully: ID={}, MRN={}", savedNote.getId(), mrn);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @Operation(
        summary = "List clinical notes",
        description = "List notes for a patient with optional filters. List response omits full content for safer browsing."
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200",
            description = "Notes retrieved successfully",
            content = @Content(
                mediaType = "application/json",
                array = @ArraySchema(schema = @Schema(implementation = NoteListResponse.class))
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
    public ResponseEntity<List<NoteListResponse>> listNotes(
            @Parameter(description = "Patient Medical Record Number", required = true, example = "MRN-2024-00001234")
            @PathVariable String mrn,
            @Parameter(description = "Filter by note type", example = "PROGRESS_NOTE")
            @RequestParam(required = false) NoteType type,
            @Parameter(description = "Filter by note status", example = "SIGNED")
            @RequestParam(required = false) NoteStatus status) {
        
        log.info("Listing notes for MRN: {}, type: {}, status: {}", mrn, type, status);

        List<Note> notes;

        // Apply filters based on query parameters
        if (type != null && status != null) {
            // Both filters - need to filter manually
            notes = clinicalNoteService.listNotesByType(mrn, type).stream()
                    .filter(note -> note.getStatus() == status)
                    .collect(Collectors.toList());
        } else if (type != null) {
            notes = clinicalNoteService.listNotesByType(mrn, type);
        } else if (status != null) {
            notes = clinicalNoteService.listNotesByStatus(mrn, status);
        } else {
            notes = clinicalNoteService.listNotes(mrn);
        }

        // Convert to lightweight list response (omits full content)
        List<NoteListResponse> response = notes.stream()
                .map(note -> new NoteListResponse(
                        note.getId(),
                        note.getType(),
                        note.getStatus(),
                        note.getCreatedAt(),
                        note.getSignedAt(),
                        note.getClinician().getClinicianId(),
                        note.getAppointment() != null ? note.getAppointment().getId() : null
                ))
                .collect(Collectors.toList());

        log.debug("Found {} notes for MRN: {}", response.size(), mrn);
        return ResponseEntity.ok(response);
    }

    @Operation(
        summary = "Get clinical note by ID",
        description = "Get a specific note with full content. Full content access is PHI access and should be audit logged."
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200",
            description = "Note retrieved successfully",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = NoteResponse.class)
            )
        ),
        @ApiResponse(
            responseCode = "401",
            description = "Unauthorized - Invalid or missing JWT token"
        ),
        @ApiResponse(
            responseCode = "404",
            description = "Note or patient not found"
        )
    })
    @GetMapping("/{id}")
    public ResponseEntity<NoteResponse> getNote(
            @Parameter(description = "Patient Medical Record Number", required = true, example = "MRN-2024-00001234")
            @PathVariable String mrn,
            @Parameter(description = "Note ID", required = true, example = "1")
            @PathVariable Long id) {
        
        log.info("Getting note ID={} for MRN: {}", id, mrn);

        Note note = clinicalNoteService.getNoteById(mrn, id)
                .orElseThrow(() -> new IllegalArgumentException("Note not found with ID: " + id));

        NoteResponse response = new NoteResponse(
                note.getId(),
                note.getType(),
                note.getContent(),
                note.getStatus(),
                note.getCreatedAt(),
                note.getSignedAt(),
                note.getClinician().getClinicianId(),
                note.getAppointment() != null ? note.getAppointment().getId() : null,
                note.getAmendsNote() != null ? note.getAmendsNote().getId() : null
        );

        return ResponseEntity.ok(response);
    }

    @Operation(
        summary = "Update draft clinical note",
        description = "Update a draft note. Only DRAFT notes can be edited. Signed, amended, or cosigned notes are immutable."
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200",
            description = "Draft note updated successfully",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = NoteResponse.class)
            )
        ),
        @ApiResponse(
            responseCode = "400",
            description = "Bad request - Note is not in DRAFT status or invalid data"
        ),
        @ApiResponse(
            responseCode = "401",
            description = "Unauthorized - Invalid or missing JWT token"
        ),
        @ApiResponse(
            responseCode = "404",
            description = "Note or patient not found"
        )
    })
    @PutMapping("/{id}")
    public ResponseEntity<NoteResponse> updateDraftNote(
            @Parameter(description = "Patient Medical Record Number", required = true, example = "MRN-2024-00001234")
            @PathVariable String mrn,
            @Parameter(description = "Note ID", required = true, example = "1")
            @PathVariable Long id,
            @Parameter(description = "Updated note details", required = true)
            @Valid @RequestBody NoteUpdateRequest request) {
        
        log.info("Updating draft note ID={} for MRN: {}", id, mrn);

        // Create note entity with updated fields
        Note updatedNote = new Note();
        updatedNote.setType(request.getType());
        updatedNote.setContent(request.getContent());

        // Update draft note
        Note savedNote = clinicalNoteService.updateDraftNote(mrn, id, updatedNote);

        // Build response
        NoteResponse response = new NoteResponse(
                savedNote.getId(),
                savedNote.getType(),
                savedNote.getContent(),
                savedNote.getStatus(),
                savedNote.getCreatedAt(),
                savedNote.getSignedAt(),
                savedNote.getClinician().getClinicianId(),
                savedNote.getAppointment() != null ? savedNote.getAppointment().getId() : null,
                savedNote.getAmendsNote() != null ? savedNote.getAmendsNote().getId() : null
        );

        log.info("Draft note updated successfully: ID={}, MRN={}", id, mrn);
        return ResponseEntity.ok(response);
    }

    @Operation(
        summary = "Sign clinical note",
        description = "Sign a draft note. Note must be in DRAFT status. Signed notes become immutable."
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200",
            description = "Note signed successfully",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = NoteResponse.class)
            )
        ),
        @ApiResponse(
            responseCode = "400",
            description = "Bad request - Note is not in DRAFT status or invalid clinician"
        ),
        @ApiResponse(
            responseCode = "401",
            description = "Unauthorized - Invalid or missing JWT token"
        ),
        @ApiResponse(
            responseCode = "404",
            description = "Note or patient not found"
        )
    })
    @PostMapping("/{id}/sign")
    public ResponseEntity<NoteResponse> signNote(
            @Parameter(description = "Patient Medical Record Number", required = true, example = "MRN-2024-00001234")
            @PathVariable String mrn,
            @Parameter(description = "Note ID", required = true, example = "1")
            @PathVariable Long id,
            @Parameter(description = "Signing clinician details", required = true)
            @Valid @RequestBody NoteSignRequest request) {
        
        log.info("Signing note ID={} for MRN: {}, clinician ID: {}", 
                id, mrn, request.getClinicianId());

        // Sign note
        Note signedNote = clinicalNoteService.signNote(mrn, id, request.getClinicianId());

        // Build response
        NoteResponse response = new NoteResponse(
                signedNote.getId(),
                signedNote.getType(),
                signedNote.getContent(),
                signedNote.getStatus(),
                signedNote.getCreatedAt(),
                signedNote.getSignedAt(),
                signedNote.getClinician().getClinicianId(),
                signedNote.getAppointment() != null ? signedNote.getAppointment().getId() : null,
                signedNote.getAmendsNote() != null ? signedNote.getAmendsNote().getId() : null
        );

        log.info("Note signed successfully: ID={}, MRN={}, signedAt: {}", 
                id, mrn, signedNote.getSignedAt());
        return ResponseEntity.ok(response);
    }

    @Operation(
        summary = "Amend signed clinical note",
        description = "Amend a signed note. Creates a new note linked to the original signed note. Original note is not modified."
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "201",
            description = "Amendment created successfully",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = NoteResponse.class)
            )
        ),
        @ApiResponse(
            responseCode = "400",
            description = "Bad request - Note is not signed or invalid data"
        ),
        @ApiResponse(
            responseCode = "401",
            description = "Unauthorized - Invalid or missing JWT token"
        ),
        @ApiResponse(
            responseCode = "404",
            description = "Note or patient not found"
        )
    })
    @PostMapping("/{id}/amend")
    public ResponseEntity<NoteResponse> amendNote(
            @Parameter(description = "Patient Medical Record Number", required = true, example = "MRN-2024-00001234")
            @PathVariable String mrn,
            @Parameter(description = "Note ID to amend", required = true, example = "1")
            @PathVariable Long id,
            @Parameter(description = "Amendment details", required = true)
            @Valid @RequestBody NoteAmendmentRequest request) {
        
        log.info("Amending note ID={} for MRN: {}, clinician ID: {}", 
                id, mrn, request.getClinicianId());

        // Create amendment
        Note amendmentNote = clinicalNoteService.amendNote(
                mrn,
                id,
                request.getContent(),
                request.getClinicianId()
        );

        // Build response
        NoteResponse response = new NoteResponse(
                amendmentNote.getId(),
                amendmentNote.getType(),
                amendmentNote.getContent(),
                amendmentNote.getStatus(),
                amendmentNote.getCreatedAt(),
                amendmentNote.getSignedAt(),
                amendmentNote.getClinician().getClinicianId(),
                amendmentNote.getAppointment() != null ? amendmentNote.getAppointment().getId() : null,
                amendmentNote.getAmendsNote() != null ? amendmentNote.getAmendsNote().getId() : null
        );

        log.info("Amendment created successfully: ID={}, amends note ID={}, MRN={}", 
                amendmentNote.getId(), id, mrn);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @Operation(
        summary = "List note amendments",
        description = "List all amendments for a specific note. Returns the amendment chain for legal traceability."
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200",
            description = "Amendments retrieved successfully",
            content = @Content(
                mediaType = "application/json",
                array = @ArraySchema(schema = @Schema(implementation = NoteListResponse.class))
            )
        ),
        @ApiResponse(
            responseCode = "401",
            description = "Unauthorized - Invalid or missing JWT token"
        ),
        @ApiResponse(
            responseCode = "404",
            description = "Note or patient not found"
        )
    })
    @GetMapping("/{id}/amendments")
    public ResponseEntity<List<NoteListResponse>> listNoteAmendments(
            @Parameter(description = "Patient Medical Record Number", required = true, example = "MRN-2024-00001234")
            @PathVariable String mrn,
            @Parameter(description = "Note ID", required = true, example = "1")
            @PathVariable Long id) {
        
        log.info("Listing amendments for note ID={}, MRN: {}", id, mrn);

        List<Note> amendments = clinicalNoteService.listNoteAmendments(mrn, id);

        // Convert to lightweight list response
        List<NoteListResponse> response = amendments.stream()
                .map(note -> new NoteListResponse(
                        note.getId(),
                        note.getType(),
                        note.getStatus(),
                        note.getCreatedAt(),
                        note.getSignedAt(),
                        note.getClinician().getClinicianId(),
                        note.getAppointment() != null ? note.getAppointment().getId() : null
                ))
                .collect(Collectors.toList());

        log.debug("Found {} amendments for note ID={}", response.size(), id);
        return ResponseEntity.ok(response);
    }
}
