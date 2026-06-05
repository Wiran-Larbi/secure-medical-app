package com.microservices.app.services.impl;

import com.microservices.app.logging.SecurityAuditLogger;
import com.microservices.app.models.*;
import com.microservices.app.repositories.DiagnosisRepository;
import com.microservices.app.repositories.MedicalRecordRepository;
import com.microservices.app.repositories.PatientRepository;
import com.microservices.app.services.CareTeamService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DiagnosisServiceImplTest {

    @Mock
    private DiagnosisRepository diagnosisRepository;

    @Mock
    private PatientRepository patientRepository;

    @Mock
    private MedicalRecordRepository medicalRecordRepository;

    @Mock
    private CareTeamService careTeamService;

    @Mock
    private SecurityAuditLogger auditLogger;

    @InjectMocks
    private DiagnosisServiceImpl diagnosisService;

    private Patient patient;
    private MedicalRecord medicalRecord;
    private Clinician clinician;
    private Diagnosis diagnosis;
    private final String MRN = "MRN123";

    @BeforeEach
    void setUp() {
        patient = new Patient();
        patient.setPatientId(1L);
        patient.setMrn(MRN);

        medicalRecord = new MedicalRecord(MRN, patient);
        medicalRecord.setArchived(false);

        clinician = new Clinician();
        clinician.setClinicianId(10L);

        diagnosis = new Diagnosis();
        diagnosis.setId(100L);
        diagnosis.setIcdCode("J01.90");
        diagnosis.setDescription("Acute sinusitis");
        diagnosis.setType(DiagnosisType.PRIMARY);
        diagnosis.setActive(true);
        diagnosis.setPatient(patient);
        diagnosis.setClinician(clinician);
        diagnosis.setDiagnosedOn(LocalDate.now());
    }

    @Test
    void addDiagnosis_Success() {
        when(patientRepository.findByMrn(MRN)).thenReturn(Optional.of(patient));
        when(medicalRecordRepository.findByPatient(patient)).thenReturn(Optional.of(medicalRecord));
        doNothing().when(careTeamService).validateClinicianAccess(MRN, clinician.getClinicianId());
        when(diagnosisRepository.save(any(Diagnosis.class))).thenReturn(diagnosis);
        when(medicalRecordRepository.save(any(MedicalRecord.class))).thenReturn(medicalRecord);

        Diagnosis result = diagnosisService.addDiagnosis(MRN, diagnosis);

        assertNotNull(result);
        assertEquals(diagnosis.getId(), result.getId());
        verify(medicalRecordRepository).save(medicalRecord);
        verify(auditLogger).logDiagnosisAdded(MRN, diagnosis.getId(), clinician.getClinicianId());
    }

    @Test
    void addDiagnosis_ArchivedMedicalRecord() {
        medicalRecord.setArchived(true);
        when(patientRepository.findByMrn(MRN)).thenReturn(Optional.of(patient));
        when(medicalRecordRepository.findByPatient(patient)).thenReturn(Optional.of(medicalRecord));

        assertThrows(IllegalStateException.class, () -> diagnosisService.addDiagnosis(MRN, diagnosis));
        verify(diagnosisRepository, never()).save(any());
    }

    @Test
    void listDiagnoses_Success() {
        when(patientRepository.findByMrn(MRN)).thenReturn(Optional.of(patient));
        when(diagnosisRepository.findByPatient(patient)).thenReturn(Collections.singletonList(diagnosis));

        List<Diagnosis> result = diagnosisService.listDiagnoses(MRN);

        assertEquals(1, result.size());
        assertEquals(diagnosis, result.get(0));
    }

    @Test
    void listActiveDiagnoses_Success() {
        when(patientRepository.findByMrn(MRN)).thenReturn(Optional.of(patient));
        when(diagnosisRepository.findByPatientAndActive(patient, true)).thenReturn(Collections.singletonList(diagnosis));

        List<Diagnosis> result = diagnosisService.listActiveDiagnoses(MRN);

        assertEquals(1, result.size());
        assertTrue(result.get(0).isActive());
    }

    @Test
    void getDiagnosisById_Success() {
        when(diagnosisRepository.findById(100L)).thenReturn(Optional.of(diagnosis));

        Optional<Diagnosis> result = diagnosisService.getDiagnosisById(100L);

        assertTrue(result.isPresent());
        assertEquals(diagnosis, result.get());
    }

    @Test
    void updateDiagnosis_Success() {
        Diagnosis updatedData = new Diagnosis();
        updatedData.setDescription("Updated description");
        updatedData.setIcdCode("J01.91");

        when(patientRepository.findByMrn(MRN)).thenReturn(Optional.of(patient));
        when(medicalRecordRepository.findByPatient(patient)).thenReturn(Optional.of(medicalRecord));
        when(diagnosisRepository.findById(100L)).thenReturn(Optional.of(diagnosis));
        when(diagnosisRepository.save(any(Diagnosis.class))).thenReturn(diagnosis);
        when(medicalRecordRepository.save(any(MedicalRecord.class))).thenReturn(medicalRecord);

        Diagnosis result = diagnosisService.updateDiagnosis(MRN, 100L, updatedData);

        assertNotNull(result);
        assertEquals("Updated description", diagnosis.getDescription());
        assertEquals("J01.91", diagnosis.getIcdCode());
        verify(medicalRecordRepository).save(medicalRecord);
        verify(auditLogger).logDiagnosisUpdated(MRN, 100L);
    }

    @Test
    void updateDiagnosis_NotBelongsToPatient() {
        Patient otherPatient = new Patient();
        otherPatient.setPatientId(2L);
        diagnosis.setPatient(otherPatient);

        when(patientRepository.findByMrn(MRN)).thenReturn(Optional.of(patient));
        when(medicalRecordRepository.findByPatient(patient)).thenReturn(Optional.of(medicalRecord));
        when(diagnosisRepository.findById(100L)).thenReturn(Optional.of(diagnosis));

        assertThrows(IllegalArgumentException.class, () -> diagnosisService.updateDiagnosis(MRN, 100L, new Diagnosis()));
        verify(diagnosisRepository, never()).save(any());
    }

    @Test
    void markDiagnosisInactive_Success() {
        when(patientRepository.findByMrn(MRN)).thenReturn(Optional.of(patient));
        when(medicalRecordRepository.findByPatient(patient)).thenReturn(Optional.of(medicalRecord));
        when(diagnosisRepository.findById(100L)).thenReturn(Optional.of(diagnosis));
        when(diagnosisRepository.save(any(Diagnosis.class))).thenReturn(diagnosis);
        when(medicalRecordRepository.save(any(MedicalRecord.class))).thenReturn(medicalRecord);

        Diagnosis result = diagnosisService.markDiagnosisInactive(MRN, 100L, "Resolved");

        assertFalse(result.isActive());
        assertEquals("Resolved", result.getResolutionReason());
        verify(auditLogger).logDiagnosisInactivated(MRN, 100L, "Resolved");
    }

    @Test
    void deleteDiagnosis_Success() {
        when(patientRepository.findByMrn(MRN)).thenReturn(Optional.of(patient));
        when(medicalRecordRepository.findByPatient(patient)).thenReturn(Optional.of(medicalRecord));
        when(diagnosisRepository.findById(100L)).thenReturn(Optional.of(diagnosis));
        when(diagnosisRepository.save(any(Diagnosis.class))).thenReturn(diagnosis);
        
        diagnosisService.deleteDiagnosis(MRN, 100L);
        
        assertFalse(diagnosis.isActive());
        assertEquals("Deleted by user", diagnosis.getResolutionReason());
    }

    @Test
    void validateDiagnosisBelongsToPatient_Success() {
        when(patientRepository.findByMrn(MRN)).thenReturn(Optional.of(patient));
        when(diagnosisRepository.findById(100L)).thenReturn(Optional.of(diagnosis));

        assertDoesNotThrow(() -> diagnosisService.validateDiagnosisBelongsToPatient(MRN, 100L));
    }
}
