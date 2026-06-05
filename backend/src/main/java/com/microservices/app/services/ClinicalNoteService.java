package com.microservices.app.services;

import com.microservices.app.models.Note;
import com.microservices.app.models.NoteStatus;
import com.microservices.app.models.NoteType;

import java.util.List;
import java.util.Optional;

/**
 * Service interface for Clinical Note draft/sign/amend workflow.
 * Handles clinical documentation with immutability rules for signed notes.
 */
public interface ClinicalNoteService {

    /**
     * Create a new draft clinical note.
     * Medical record must not be archived.
     * Clinician should be active on the patient's care team or emergency access must exist.
     * New notes start in DRAFT status.
     *
     * @param mrn the patient's MRN
     * @param note the note to create
     * @return the created draft note
     * @throws IllegalArgumentException if patient, clinician, or record not found
     * @throws IllegalStateException if medical record is archived
     * @throws SecurityException if clinician is not authorized
     */
    Note createDraftNote(String mrn, Note note);

    /**
     * List all notes for a patient.
     *
     * @param mrn the patient's MRN
     * @return list of all notes
     * @throws IllegalArgumentException if patient not found
     */
    List<Note> listNotes(String mrn);

    /**
     * List notes filtered by type.
     *
     * @param mrn the patient's MRN
     * @param type the note type to filter by
     * @return list of notes matching the type
     * @throws IllegalArgumentException if patient not found
     */
    List<Note> listNotesByType(String mrn, NoteType type);

    /**
     * List notes filtered by status.
     *
     * @param mrn the patient's MRN
     * @param status the note status to filter by
     * @return list of notes matching the status
     * @throws IllegalArgumentException if patient not found
     */
    List<Note> listNotesByStatus(String mrn, NoteStatus status);

    /**
     * Get a specific note by ID with full content.
     *
     * @param mrn the patient's MRN
     * @param noteId the note ID
     * @return Optional containing the note if found
     * @throws IllegalArgumentException if note does not belong to patient
     */
    Optional<Note> getNoteById(String mrn, Long noteId);

    /**
     * Update a draft note.
     * Only DRAFT notes can be edited.
     * Signed, amended, or cosigned notes are immutable.
     *
     * @param mrn the patient's MRN
     * @param noteId the note ID
     * @param updatedNote the updated note content
     * @return the updated note
     * @throws IllegalArgumentException if patient or note not found
     * @throws IllegalStateException if note is not in DRAFT status or medical record is archived
     */
    Note updateDraftNote(String mrn, Long noteId, Note updatedNote);

    /**
     * Sign a draft note.
     * Note must be in DRAFT status.
     * Sets signedAt timestamp and changes status to SIGNED.
     * Signed notes become immutable.
     *
     * @param mrn the patient's MRN
     * @param noteId the note ID
     * @param clinicianId the ID of the clinician signing the note
     * @return the signed note
     * @throws IllegalArgumentException if patient, note, or clinician not found
     * @throws IllegalStateException if note is not in DRAFT status
     * @throws SecurityException if clinician is not authorized to sign
     */
    Note signNote(String mrn, Long noteId, Long clinicianId);

    /**
     * Amend a signed note.
     * Creates a new note linked to the original signed note.
     * Original note is not modified.
     * Medical record must not be archived.
     *
     * @param mrn the patient's MRN
     * @param originalNoteId the ID of the signed note to amend
     * @param amendmentContent the amendment content
     * @param clinicianId the ID of the clinician creating the amendment
     * @return the new amendment note
     * @throws IllegalArgumentException if patient, note, or clinician not found
     * @throws IllegalStateException if original note is not signed or medical record is archived
     * @throws SecurityException if clinician is not authorized
     */
    Note amendNote(String mrn, Long originalNoteId, String amendmentContent, Long clinicianId);

    /**
     * List all amendments for a specific note.
     * Returns the amendment chain for legal traceability.
     *
     * @param mrn the patient's MRN
     * @param originalNoteId the ID of the original note
     * @return list of amendment notes
     * @throws IllegalArgumentException if patient or note not found
     */
    List<Note> listNoteAmendments(String mrn, Long originalNoteId);

    /**
     * Delete a draft note.
     * Only DRAFT notes can be deleted.
     * Signed notes cannot be deleted.
     *
     * @param mrn the patient's MRN
     * @param noteId the note ID
     * @throws IllegalArgumentException if patient or note not found
     * @throws IllegalStateException if note is not in DRAFT status
     */
    void deleteDraftNote(String mrn, Long noteId);

    /**
     * Validate that a note belongs to the specified patient.
     *
     * @param mrn the patient's MRN
     * @param noteId the note ID
     * @throws IllegalArgumentException if note does not belong to patient
     */
    void validateNoteBelongsToPatient(String mrn, Long noteId);

    /**
     * Check if a note is signed.
     *
     * @param noteId the note ID
     * @return true if note is signed, false otherwise
     */
    boolean isNoteSigned(Long noteId);
}
