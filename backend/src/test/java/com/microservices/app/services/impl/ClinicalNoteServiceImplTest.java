package com.microservices.app.services.impl;

import com.microservices.app.logging.SecurityAuditLogger;
import com.microservices.app.models.Clinician;
import com.microservices.app.models.MedicalRecord;
import com.microservices.app.models.Note;
import com.microservices.app.models.NoteStatus;
import com.microservices.app.models.NoteType;
import com.microservices.app.models.Patient;
import com.microservices.app.repositories.ClinicianRepository;
import com.microservices.app.repositories.MedicalRecordRepository;
import com.microservices.app.repositories.NoteRepository;
import com.microservices.app.repositories.PatientRepository;
import com.microservices.app.services.CareTeamService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ClinicalNoteServiceImplTest {

    @Mock
    private NoteRepository noteRepository;
    @Mock
    private PatientRepository patientRepository;
    @Mock
    private ClinicianRepository clinicianRepository;
    @Mock
    private MedicalRecordRepository medicalRecordRepository;
    @Mock
    private CareTeamService careTeamService;
    @Mock
    private SecurityAuditLogger auditLogger;

    @InjectMocks
    private ClinicalNoteServiceImpl clinicalNoteService;

    private Patient testPatient;
    private Clinician testClinician;
    private MedicalRecord testMedicalRecord;
    private Note testNote;
    private final String MRN = "MRN12345";
    private final Long NOTE_ID = 100L;
    private final Long CLINICIAN_ID = 10L;

    @BeforeEach
    void setUp() {
        testPatient = new Patient();
        testPatient.setPatientId(1L);
        testPatient.setMrn(MRN);

        testClinician = new Clinician();
        testClinician.setClinicianId(CLINICIAN_ID);

        testMedicalRecord = new MedicalRecord();
        testMedicalRecord.setPatient(testPatient);
        testMedicalRecord.setArchived(false);

        testNote = new Note();
        testNote.setId(NOTE_ID);
        testNote.setPatient(testPatient);
        testNote.setClinician(testClinician);
        testNote.setStatus(NoteStatus.DRAFT);
        testNote.setType(NoteType.PROGRESS);
        testNote.setContent("Patient is doing well.");
    }

    @Test
    void createDraftNote_Success() {
        when(patientRepository.findByMrn(MRN)).thenReturn(Optional.of(testPatient));
        when(medicalRecordRepository.findByPatient(testPatient)).thenReturn(Optional.of(testMedicalRecord));
        doNothing().when(careTeamService).validateClinicianAccess(MRN, CLINICIAN_ID);
        when(noteRepository.save(any(Note.class))).thenReturn(testNote);

        Note newNote = new Note();
        newNote.setClinician(testClinician);
        newNote.setType(NoteType.PROGRESS);
        newNote.setContent("Patient is doing well.");

        Note result = clinicalNoteService.createDraftNote(MRN, newNote);

        assertNotNull(result);
        assertEquals(NoteStatus.DRAFT, result.getStatus());
        assertEquals(testPatient, result.getPatient());
        assertNull(result.getSignedAt());

        verify(medicalRecordRepository).save(testMedicalRecord);
        verify(auditLogger).logNoteCreated(MRN, NOTE_ID, CLINICIAN_ID);
    }

    @Test
    void createDraftNote_PatientNotFound_ThrowsException() {
        when(patientRepository.findByMrn(MRN)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> clinicalNoteService.createDraftNote(MRN, testNote));
        verify(noteRepository, never()).save(any());
    }

    @Test
    void createDraftNote_MedicalRecordArchived_ThrowsException() {
        testMedicalRecord.setArchived(true);
        when(patientRepository.findByMrn(MRN)).thenReturn(Optional.of(testPatient));
        when(medicalRecordRepository.findByPatient(testPatient)).thenReturn(Optional.of(testMedicalRecord));

        assertThrows(IllegalStateException.class, () -> clinicalNoteService.createDraftNote(MRN, testNote));
        verify(noteRepository, never()).save(any());
    }

    @Test
    void listNotes_Success() {
        when(patientRepository.findByMrn(MRN)).thenReturn(Optional.of(testPatient));
        when(noteRepository.findAll()).thenReturn(Arrays.asList(testNote));

        List<Note> results = clinicalNoteService.listNotes(MRN);

        assertEquals(1, results.size());
        assertEquals(NOTE_ID, results.get(0).getId());
    }

    @Test
    void listNotesByType_Success() {
        when(patientRepository.findByMrn(MRN)).thenReturn(Optional.of(testPatient));
        when(noteRepository.findAll()).thenReturn(Arrays.asList(testNote));

        List<Note> results = clinicalNoteService.listNotesByType(MRN, NoteType.PROGRESS);

        assertEquals(1, results.size());
    }

    @Test
    void listNotesByStatus_Success() {
        when(patientRepository.findByMrn(MRN)).thenReturn(Optional.of(testPatient));
        when(noteRepository.findAll()).thenReturn(Arrays.asList(testNote));

        List<Note> results = clinicalNoteService.listNotesByStatus(MRN, NoteStatus.DRAFT);

        assertEquals(1, results.size());
    }

    @Test
    void getNoteById_Success() {
        when(patientRepository.findByMrn(MRN)).thenReturn(Optional.of(testPatient));
        when(noteRepository.findById(NOTE_ID)).thenReturn(Optional.of(testNote));

        Optional<Note> result = clinicalNoteService.getNoteById(MRN, NOTE_ID);

        assertTrue(result.isPresent());
        assertEquals(NOTE_ID, result.get().getId());
    }

    @Test
    void updateDraftNote_Success() {
        when(patientRepository.findByMrn(MRN)).thenReturn(Optional.of(testPatient));
        when(medicalRecordRepository.findByPatient(testPatient)).thenReturn(Optional.of(testMedicalRecord));
        when(noteRepository.findById(NOTE_ID)).thenReturn(Optional.of(testNote));
        when(noteRepository.save(any(Note.class))).thenReturn(testNote);

        Note updateInfo = new Note();
        updateInfo.setContent("Updated content");

        Note result = clinicalNoteService.updateDraftNote(MRN, NOTE_ID, updateInfo);

        assertNotNull(result);
        assertEquals("Updated content", testNote.getContent());
        verify(medicalRecordRepository).save(testMedicalRecord);
        verify(auditLogger).logNoteUpdated(MRN, NOTE_ID);
    }

    @Test
    void updateDraftNote_SignedNote_ThrowsException() {
        testNote.setStatus(NoteStatus.SIGNED);
        when(patientRepository.findByMrn(MRN)).thenReturn(Optional.of(testPatient));
        when(medicalRecordRepository.findByPatient(testPatient)).thenReturn(Optional.of(testMedicalRecord));
        when(noteRepository.findById(NOTE_ID)).thenReturn(Optional.of(testNote));

        assertThrows(IllegalStateException.class, () -> clinicalNoteService.updateDraftNote(MRN, NOTE_ID, testNote));
        verify(noteRepository, never()).save(any());
    }

    @Test
    void signNote_Success() {
        when(patientRepository.findByMrn(MRN)).thenReturn(Optional.of(testPatient));
        when(clinicianRepository.findById(CLINICIAN_ID)).thenReturn(Optional.of(testClinician));
        when(noteRepository.findById(NOTE_ID)).thenReturn(Optional.of(testNote));
        when(noteRepository.save(any(Note.class))).thenReturn(testNote);

        Note result = clinicalNoteService.signNote(MRN, NOTE_ID, CLINICIAN_ID);

        assertNotNull(result);
        assertEquals(NoteStatus.SIGNED, result.getStatus());
        assertNotNull(result.getSignedAt());
        verify(auditLogger).logNoteSigned(MRN, NOTE_ID, CLINICIAN_ID);
    }

    @Test
    void amendNote_Success() {
        testNote.setStatus(NoteStatus.SIGNED); // Original note must be signed
        
        when(patientRepository.findByMrn(MRN)).thenReturn(Optional.of(testPatient));
        when(medicalRecordRepository.findByPatient(testPatient)).thenReturn(Optional.of(testMedicalRecord));
        when(clinicianRepository.findById(CLINICIAN_ID)).thenReturn(Optional.of(testClinician));
        when(noteRepository.findById(NOTE_ID)).thenReturn(Optional.of(testNote));
        
        Note amendmentSaved = new Note();
        amendmentSaved.setId(200L);
        amendmentSaved.setStatus(NoteStatus.DRAFT);
        amendmentSaved.setType(NoteType.AMENDMENT);
        
        when(noteRepository.save(any(Note.class))).thenReturn(amendmentSaved);

        Note result = clinicalNoteService.amendNote(MRN, NOTE_ID, "Amended content", CLINICIAN_ID);

        assertNotNull(result);
        assertEquals(200L, result.getId());
        verify(medicalRecordRepository).save(testMedicalRecord);
        verify(auditLogger).logNoteAmended(MRN, NOTE_ID, 200L, CLINICIAN_ID);
    }

    @Test
    void amendNote_OriginalNotSigned_ThrowsException() {
        // testNote is DRAFT
        when(patientRepository.findByMrn(MRN)).thenReturn(Optional.of(testPatient));
        when(medicalRecordRepository.findByPatient(testPatient)).thenReturn(Optional.of(testMedicalRecord));
        when(clinicianRepository.findById(CLINICIAN_ID)).thenReturn(Optional.of(testClinician));
        when(noteRepository.findById(NOTE_ID)).thenReturn(Optional.of(testNote));

        assertThrows(IllegalStateException.class, () -> 
                clinicalNoteService.amendNote(MRN, NOTE_ID, "Amended content", CLINICIAN_ID));
        verify(noteRepository, never()).save(any());
    }

    @Test
    void listNoteAmendments_Success() {
        Note amendment = new Note();
        amendment.setId(200L);
        amendment.setAmendsNote(testNote);

        when(patientRepository.findByMrn(MRN)).thenReturn(Optional.of(testPatient));
        when(noteRepository.findById(NOTE_ID)).thenReturn(Optional.of(testNote));
        when(noteRepository.findAll()).thenReturn(Arrays.asList(testNote, amendment));

        List<Note> results = clinicalNoteService.listNoteAmendments(MRN, NOTE_ID);

        assertEquals(1, results.size());
        assertEquals(200L, results.get(0).getId());
    }

    @Test
    void deleteDraftNote_Success() {
        when(patientRepository.findByMrn(MRN)).thenReturn(Optional.of(testPatient));
        when(noteRepository.findById(NOTE_ID)).thenReturn(Optional.of(testNote));

        clinicalNoteService.deleteDraftNote(MRN, NOTE_ID);

        verify(noteRepository).delete(testNote);
        verify(auditLogger).logNoteDeleted(MRN, NOTE_ID);
    }

    @Test
    void deleteDraftNote_SignedNote_ThrowsException() {
        testNote.setStatus(NoteStatus.SIGNED);
        when(patientRepository.findByMrn(MRN)).thenReturn(Optional.of(testPatient));
        when(noteRepository.findById(NOTE_ID)).thenReturn(Optional.of(testNote));

        assertThrows(IllegalStateException.class, () -> clinicalNoteService.deleteDraftNote(MRN, NOTE_ID));
        verify(noteRepository, never()).delete(any());
    }

    @Test
    void isNoteSigned_Success() {
        testNote.setStatus(NoteStatus.SIGNED);
        when(noteRepository.findById(NOTE_ID)).thenReturn(Optional.of(testNote));

        boolean result = clinicalNoteService.isNoteSigned(NOTE_ID);

        assertTrue(result);
    }
}
