package com.microservices.app.controllers;

import com.microservices.app.models.Note;
import com.microservices.app.security.request.NoteRequest;
import com.microservices.app.services.NoteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/notes")
@Validated
@Tag(name = "Notes", description = "User note management")
@SecurityRequirement(name = "bearerAuth")
public class NoteController {

    private static final Logger logger = LoggerFactory.getLogger(NoteController.class);

    @Autowired
    private NoteService noteService;

    @Operation(
            summary = "Create note",
            description = "Create a new note for the authenticated user"
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Note created successfully",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = Note.class))
            ),
            @ApiResponse(responseCode = "400", description = "Invalid request data"),
            @ApiResponse(responseCode = "401", description = "Unauthorized - authentication required")
    })
    @PostMapping
    public Note createNote(@Valid @RequestBody NoteRequest request,
                           @Parameter(hidden = true) @AuthenticationPrincipal UserDetails userDetails,
                           @Parameter(hidden = true) HttpServletRequest httpRequest) {
        String username = userDetails.getUsername();
        String ip = httpRequest.getRemoteAddr();
        logger.info("User {} creating note from IP: {}", username, ip);
        
        try {
            Note note = noteService.createNoteForUser(username, request.getContent());
            logger.info("Note created successfully with ID: {} for user: {}", note.getId(), username);
            return note;
        } catch (Exception e) {
            logger.error("Failed to create note for user {}: {}", username, e.getMessage(), e);
            throw e;
        }
    }

    @Operation(
            summary = "Get user notes",
            description = "Retrieve all notes for the authenticated user"
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Notes retrieved successfully",
                    content = @Content(
                            mediaType = "application/json",
                            array = @ArraySchema(schema = @Schema(implementation = Note.class))
                    )
            ),
            @ApiResponse(responseCode = "401", description = "Unauthorized - authentication required")
    })
    @GetMapping
    public List<Note> getUserNotes(@Parameter(hidden = true) @AuthenticationPrincipal UserDetails userDetails,
                                    @Parameter(hidden = true) HttpServletRequest request) {
        String username = userDetails.getUsername();
        String ip = request.getRemoteAddr();
        logger.info("User {} retrieving notes from IP: {}", username, ip);
        
        try {
            List<Note> notes = noteService.getNotesForUser(username);
            logger.info("Successfully retrieved {} notes for user: {}", notes.size(), username);
            return notes;
        } catch (Exception e) {
            logger.error("Failed to retrieve notes for user {}: {}", username, e.getMessage(), e);
            throw e;
        }
    }

    @Operation(
            summary = "Update note",
            description = "Update an existing note for the authenticated user"
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Note updated successfully",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = Note.class))
            ),
            @ApiResponse(responseCode = "400", description = "Invalid request data or note ID"),
            @ApiResponse(responseCode = "401", description = "Unauthorized - authentication required"),
            @ApiResponse(responseCode = "403", description = "Forbidden - note belongs to another user"),
            @ApiResponse(responseCode = "404", description = "Note not found")
    })
    @PutMapping("/{noteId}")
    public Note updateNote(@Parameter(description = "Note ID to update", example = "1", required = true)
                           @PathVariable @Min(value = 1, message = "Note ID must be greater than 0") Long noteId,
                           @Valid @RequestBody NoteRequest request,
                           @Parameter(hidden = true) @AuthenticationPrincipal UserDetails userDetails,
                           @Parameter(hidden = true) HttpServletRequest httpRequest) {
        String username = userDetails.getUsername();
        String ip = httpRequest.getRemoteAddr();
        logger.info("User {} updating note ID: {} from IP: {}", username, noteId, ip);
        
        try {
            Note note = noteService.updateNoteForUser(noteId, request.getContent(), username);
            logger.info("Note ID: {} updated successfully by user: {}", noteId, username);
            return note;
        } catch (Exception e) {
            logger.error("Failed to update note ID: {} for user {}: {}", noteId, username, e.getMessage(), e);
            throw e;
        }
    }

    @Operation(
            summary = "Delete note",
            description = "Delete a note for the authenticated user"
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Note deleted successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid note ID"),
            @ApiResponse(responseCode = "401", description = "Unauthorized - authentication required"),
            @ApiResponse(responseCode = "403", description = "Forbidden - note belongs to another user"),
            @ApiResponse(responseCode = "404", description = "Note not found")
    })
    @DeleteMapping("/{noteId}")
    public void deleteNote(@Parameter(description = "Note ID to delete", example = "1", required = true)
                           @PathVariable @Min(value = 1, message = "Note ID must be greater than 0") Long noteId,
                           @Parameter(hidden = true) @AuthenticationPrincipal UserDetails userDetails,
                           @Parameter(hidden = true) HttpServletRequest request) {
        String username = userDetails.getUsername();
        String ip = request.getRemoteAddr();
        logger.info("User {} deleting note ID: {} from IP: {}", username, noteId, ip);
        
        try {
            noteService.deleteNoteForUser(noteId, username);
            logger.info("Note ID: {} deleted successfully by user: {}", noteId, username);
        } catch (Exception e) {
            logger.error("Failed to delete note ID: {} for user {}: {}", noteId, username, e.getMessage(), e);
            throw e;
        }
    }
}