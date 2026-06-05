package com.microservices.app.services.impl;

import com.microservices.app.logging.SecurityAuditLogger;
import com.microservices.app.models.Clinician;
import com.microservices.app.models.MedicalRecord;
import com.microservices.app.models.Note;
import com.microservices.app.models.NoteStatus;
import com.microservices.app.models.NoteType;
import com.microservices.app.models.Patient;
import com.microservices.app.models.RecordStatus;
import com.microservices.app.repositories.ClinicianRepository;
import com.microservices.app.repositories.MedicalRecordRepository;
import com.microservices.app.repositories.NoteRepository;
import com.microservices.app.repositories.PatientRepository;
import com.microservices.app.services.CareTeamService;
import com.microservices.app.services.ClinicalNoteService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class ClinicalNoteServiceImpl implements ClinicalNoteService {

    private final NoteRepository noteRepository;
    private final PatientRepository patientRepository;
    private final ClinicianRepository clinicianRepository;
    private final MedicalRecordRepository medicalRecordRepository;
    private final CareTeamService careTeamService;
    private final SecurityAuditLogger auditLogger;

    @Override
    public Note createDraftNote(String mrn, Note note) {
        log.info("Creating draft note for patient MRN: {}", mrn);
        
        // Validate patient exists
        Patient patient = patientRepository.findByMrn(mrn)
                .orElseThrow(() -> new IllegalArgumentException("Patient not found with MRN: " + mrn));

        // Validate medical record exists and is not archived
        MedicalRecord medicalRecord = medicalRecordRepository.findByPatient(patient)
                .orElseThrow(() -> new IllegalArgumentException("Medical record not found for patient MRN: " + mrn));
        
        if (medicalRecord.isArchived()) {
            throw new IllegalStateException("Cannot create note for archived medical record");
        }

        // Validate clinician authorization (must be on active care team)
        if (note.getClinician() != null) {
            careTeamService.validateClinicianAccess(mrn, note.getClinician().getClinicianId());
        } else {
            throw new IllegalArgumentException("Clinician is required for clinical note");
        }

        // Set patient and default values
        note.setPatient(patient);
        note.setStatus(NoteStatus.DRAFT);
        note.setSignedAt(null); // Ensure not signed

        Note saved = noteRepository.save(note);
        
        // Touch medical record
        medicalRecord.setLastUpdatedAt(Instant.now());
        medicalRecordRepository.save(medicalRecord);
        
        // Audit log
        auditLogger.logNoteCreated(mrn, saved.getId(), note.getClinician().getClinicianId());
        log.info("Draft note created successfully: ID={}, MRN={}", saved.getId(), mrn);
        
        return saved;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Note> listNotes(String mrn) {
        log.debug("Listing all notes for patient MRN: {}", mrn);
        
        Patient patient = patientRepository.findByMrn(mrn)
                .orElseThrow(() -> new IllegalArgumentException("Patient not found with MRN: " + mrn));
        
        return noteRepository.findAll().stream()
                .filter(note -> note.getPatient().getPatientId().equals(patient.getPatientId()))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Note> listNotesByType(String mrn, NoteType type) {
        log.debug("Listing notes by type {} for patient MRN: {}", type, mrn);
        
        Patient patient = patientRepository.findByMrn(mrn)
                .orElseThrow(() -> new IllegalArgumentException("Patient not found with MRN: " + mrn));
        
        return noteRepository.findAll().stream()
                .filter(note -> note.getPatient().getPatientId().equals(patient.getPatientId()))
                .filter(note -> note.getType() == type)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Note> listNotesByStatus(String mrn, NoteStatus status) {
        log.debug("Listing notes by status {} for patient MRN: {}", status, mrn);
        
        Patient patient = patientRepository.findByMrn(mrn)
                .orElseThrow(() -> new IllegalArgumentException("Patient not found with MRN: " + mrn));
        
        return noteRepository.findAll().stream()
                .filter(note -> note.getPatient().getPatientId().equals(patient.getPatientId()))
                .filter(note -> note.getStatus() == status)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Note> getNoteById(String mrn, Long noteId) {
        log.debug("Getting note by ID: {}, MRN: {}", noteId, mrn);
        
        // Validate note belongs to patient
        validateNoteBelongsToPatient(mrn, noteId);
        
        return noteRepository.findById(noteId);
    }

    @Override
    public Note updateDraftNote(String mrn, Long noteId, Note updatedNote) {
        log.info("Updating draft note: ID={}, MRN={}", noteId, mrn);
        
        // Validate patient exists
        Patient patient = patientRepository.findByMrn(mrn)
                .orElseThrow(() -> new IllegalArgumentException("Patient not found with MRN: " + mrn));

        // Validate medical record is not archived
        MedicalRecord medicalRecord = medicalRecordRepository.findByPatient(patient)
                .orElseThrow(() -> new IllegalArgumentException("Medical record not found for patient MRN: " + mrn));
        
        if (medicalRecord.isArchived()) {
            throw new IllegalStateException("Cannot update note in archived medical record");
        }

        // Get existing note
        Note note = noteRepository.findById(noteId)
                .orElseThrow(() -> new IllegalArgumentException("Note not found with ID: " + noteId));

        // Validate note belongs to patient
        validateNoteBelongsToPatient(mrn, noteId);

        // Only DRAFT notes can be edited (immutability for signed notes)
        if (note.getStatus() != NoteStatus.DRAFT) {
            throw new IllegalStateException("Only DRAFT notes can be edited. Signed notes are immutable.");
        }

        // Update fields
        if (updatedNote.getContent() != null) {
            note.setContent(updatedNote.getContent());
        }
        if (updatedNote.getType() != null) {
            note.setType(updatedNote.getType());
        }

        Note saved = noteRepository.save(note);
        
        // Touch medical record
        medicalRecord.setLastUpdatedAt(Instant.now());
        medicalRecordRepository.save(medicalRecord);
        
        // Audit log
        auditLogger.logNoteUpdated(mrn, noteId);
        log.info("Draft note updated successfully: ID={}", noteId);
        
        return saved;
    }

    @Override
    public Note signNote(String mrn, Long noteId, Long clinicianId) {
        log.info("Signing note: ID={}, MRN={}, ClinicianID={}", noteId, mrn, clinicianId);
        
        // Validate patient exists
        Patient patient = patientRepository.findByMrn(mrn)
                .orElseThrow(() -> new IllegalArgumentException("Patient not found with MRN: " + mrn));

        // Validate clinician exists
        Clinician clinician = clinicianRepository.findById(clinicianId)
                .orElseThrow(() -> new IllegalArgumentException("Clinician not found with ID: " + clinicianId));

        // Validate clinician authorization
        careTeamService.validateClinicianAccess(mrn, clinicianId);

        // Get existing note
        Note note = noteRepository.findById(noteId)
                .orElseThrow(() -> new IllegalArgumentException("Note not found with ID: " + noteId));

        // Validate note belongs to patient
        validateNoteBelongsToPatient(mrn, noteId);

        // Note must be in DRAFT status
        if (note.getStatus() != NoteStatus.DRAFT) {
            throw new IllegalStateException("Only DRAFT notes can be signed");
        }

        // Sign the note (becomes immutable)
        note.setStatus(NoteStatus.SIGNED);
        note.setSignedAt(Instant.now());

        Note saved = noteRepository.save(note);
        
        // Audit log
        auditLogger.logNoteSigned(mrn, noteId, clinicianId);
        log.info("Note signed successfully: ID={}", noteId);
        
        return saved;
    }

    @Override
    public Note amendNote(String mrn, Long originalNoteId, String amendmentContent, Long clinicianId) {
        log.info("Amending note: OriginalID={}, MRN={}, ClinicianID={}", originalNoteId, mrn, clinicianId);
        
        // Validate patient exists
        Patient patient = patientRepository.findByMrn(mrn)
                .orElseThrow(() -> new IllegalArgumentException("Patient not found with MRN: " + mrn));

        // Validate medical record is not archived
        MedicalRecord medicalRecord = medicalRecordRepository.findByPatient(patient)
                .orElseThrow(() -> new IllegalArgumentException("Medical record not found for patient MRN: " + mrn));
        
        if (medicalRecord.isArchived()) {
            throw new IllegalStateException("Cannot amend note in archived medical record");
        }

        // Validate clinician exists
        Clinician clinician = clinicianRepository.findById(clinicianId)
                .orElseThrow(() -> new IllegalArgumentException("Clinician not found with ID: " + clinicianId));

        // Validate clinician authorization
        careTeamService.validateClinicianAccess(mrn, clinicianId);

        // Get original note
        Note originalNote = noteRepository.findById(originalNoteId)
                .orElseThrow(() -> new IllegalArgumentException("Original note not found with ID: " + originalNoteId));

        // Validate original note belongs to patient
        validateNoteBelongsToPatient(mrn, originalNoteId);

        // Original note must be signed
        if (originalNote.getStatus() != NoteStatus.SIGNED) {
            throw new IllegalStateException("Only SIGNED notes can be amended");
        }

        // Create new amendment note (original is not modified)
        Note amendmentNote = new Note();
        amendmentNote.setPatient(patient);
        amendmentNote.setClinician(clinician);
        amendmentNote.setType(NoteType.AMENDMENT);
        amendmentNote.setContent(amendmentContent);
        amendmentNote.setStatus(NoteStatus.DRAFT); // Amendment starts as draft
        amendmentNote.setAmendsNote(originalNote); // Link to original

        Note saved = noteRepository.save(amendmentNote);
        
        // Touch medical record
        medicalRecord.setLastUpdatedAt(Instant.now());
        medicalRecordRepository.save(medicalRecord);
        
        // Audit log
        auditLogger.logNoteAmended(mrn, originalNoteId, saved.getId(), clinicianId);
        log.info("Amendment note created successfully: ID={}, OriginalID={}", saved.getId(), originalNoteId);
        
        return saved;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Note> listNoteAmendments(String mrn, Long originalNoteId) {
        log.debug("Listing amendments for note: ID={}, MRN={}", originalNoteId, mrn);
        
        // Validate patient exists
        Patient patient = patientRepository.findByMrn(mrn)
                .orElseThrow(() -> new IllegalArgumentException("Patient not found with MRN: " + mrn));

        // Validate original note exists and belongs to patient
        validateNoteBelongsToPatient(mrn, originalNoteId);
        
        Note originalNote = noteRepository.findById(originalNoteId)
                .orElseThrow(() -> new IllegalArgumentException("Original note not found with ID: " + originalNoteId));

        // Find all amendments
        return noteRepository.findAll().stream()
                .filter(note -> note.getAmendsNote() != null)
                .filter(note -> note.getAmendsNote().getId().equals(originalNoteId))
                .toList();
    }

    @Override
    public void deleteDraftNote(String mrn, Long noteId) {
        log.info("Deleting draft note: ID={}, MRN={}", noteId, mrn);
        
        // Validate patient exists
        Patient patient = patientRepository.findByMrn(mrn)
                .orElseThrow(() -> new IllegalArgumentException("Patient not found with MRN: " + mrn));

        // Get note
        Note note = noteRepository.findById(noteId)
                .orElseThrow(() -> new IllegalArgumentException("Note not found with ID: " + noteId));

        // Validate note belongs to patient
        validateNoteBelongsToPatient(mrn, noteId);

        // Only DRAFT notes can be deleted
        if (note.getStatus() != NoteStatus.DRAFT) {
            throw new IllegalStateException("Only DRAFT notes can be deleted. Signed notes cannot be deleted.");
        }

        noteRepository.delete(note);
        
        // Audit log
        auditLogger.logNoteDeleted(mrn, noteId);
        log.info("Draft note deleted successfully: ID={}", noteId);
    }

    @Override
    @Transactional(readOnly = true)
    public void validateNoteBelongsToPatient(String mrn, Long noteId) {
        log.debug("Validating note belongs to patient: NoteID={}, MRN={}", noteId, mrn);
        
        Patient patient = patientRepository.findByMrn(mrn)
                .orElseThrow(() -> new IllegalArgumentException("Patient not found with MRN: " + mrn));
        
        Note note = noteRepository.findById(noteId)
                .orElseThrow(() -> new IllegalArgumentException("Note not found with ID: " + noteId));
        
        if (!note.getPatient().getPatientId().equals(patient.getPatientId())) {
            throw new IllegalArgumentException("Note does not belong to patient with MRN: " + mrn);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isNoteSigned(Long noteId) {
        log.debug("Checking if note is signed: ID={}", noteId);
        
        return noteRepository.findById(noteId)
                .map(note -> note.getStatus() == NoteStatus.SIGNED)
                .orElse(false);
    }
}
