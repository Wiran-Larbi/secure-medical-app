package com.microservices.app.services.impl;

import com.microservices.app.logging.SecurityAuditLogger;
import com.microservices.app.models.EmergencyAccess;
import com.microservices.app.models.MedicalRecord;
import com.microservices.app.models.Patient;
import com.microservices.app.models.RecordStatus;
import com.microservices.app.repositories.EmergencyAccessRepository;
import com.microservices.app.repositories.MedicalRecordRepository;
import com.microservices.app.repositories.PatientRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class MedicalRecordServiceImplTest {

    @Mock
    private MedicalRecordRepository medicalRecordRepository;

    @Mock
    private PatientRepository patientRepository;

    @Mock
    private EmergencyAccessRepository emergencyAccessRepository;

    @Mock
    private SecurityAuditLogger auditLogger;

    @InjectMocks
    private MedicalRecordServiceImpl medicalRecordService;

    private Patient patient;
    private MedicalRecord medicalRecord;
    private final String mrn = "MRN12345";

    @BeforeEach
    void setUp() {
        patient = new Patient();
        patient.setPatientId(1L);
        patient.setMrn(mrn);

        medicalRecord = new MedicalRecord();
        medicalRecord.setRecordId(100L);
        medicalRecord.setPatient(patient);
        medicalRecord.setStatus(RecordStatus.ACTIVE);
        medicalRecord.setArchived(false);

        patient.setMedicalRecord(medicalRecord);
    }

    @Test
    void getMedicalRecordByMrn_Success() {
        when(medicalRecordRepository.findByMrn(mrn)).thenReturn(Optional.of(medicalRecord));

        Optional<MedicalRecord> result = medicalRecordService.getMedicalRecordByMrn(mrn);

        assertTrue(result.isPresent());
        assertEquals(medicalRecord.getRecordId(), result.get().getRecordId());
        verify(medicalRecordRepository).findByMrn(mrn);
    }

    @Test
    void getMedicalRecordByPatientId_Success() {
        when(patientRepository.findById(1L)).thenReturn(Optional.of(patient));

        Optional<MedicalRecord> result = medicalRecordService.getMedicalRecordByPatientId(1L);

        assertTrue(result.isPresent());
        assertEquals(medicalRecord.getRecordId(), result.get().getRecordId());
        verify(patientRepository).findById(1L);
    }

    @Test
    void getMedicalRecordByPatientId_PatientNotFound() {
        when(patientRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> medicalRecordService.getMedicalRecordByPatientId(1L));
        verify(patientRepository).findById(1L);
    }

    @Test
    void updateRecordStatus_Success() {
        when(medicalRecordRepository.findByMrn(mrn)).thenReturn(Optional.of(medicalRecord));
        when(medicalRecordRepository.save(any(MedicalRecord.class))).thenReturn(medicalRecord);

        MedicalRecord result = medicalRecordService.updateRecordStatus(mrn, RecordStatus.INACTIVE, "Reason");

        assertNotNull(result);
        assertEquals(RecordStatus.INACTIVE, result.getStatus());
        verify(medicalRecordRepository).save(medicalRecord);
        verify(auditLogger).logMedicalRecordStatusChange(mrn, RecordStatus.INACTIVE.name(), "Reason");
    }

    @Test
    void updateRecordStatus_DeceasedTransitionException() {
        medicalRecord.setStatus(RecordStatus.DECEASED);
        when(medicalRecordRepository.findByMrn(mrn)).thenReturn(Optional.of(medicalRecord));

        assertThrows(IllegalArgumentException.class, () -> medicalRecordService.updateRecordStatus(mrn, RecordStatus.ACTIVE, "Reason"));
    }

    @Test
    void archiveRecord_Success() {
        when(medicalRecordRepository.findByMrn(mrn)).thenReturn(Optional.of(medicalRecord));
        when(medicalRecordRepository.save(any(MedicalRecord.class))).thenReturn(medicalRecord);

        MedicalRecord result = medicalRecordService.archiveRecord(mrn, "Archiving");

        assertTrue(result.isArchived());
        verify(medicalRecordRepository).save(medicalRecord);
        verify(auditLogger).logMedicalRecordArchived(mrn, "Archiving");
    }

    @Test
    void archiveRecord_AlreadyArchived() {
        medicalRecord.setArchived(true);
        when(medicalRecordRepository.findByMrn(mrn)).thenReturn(Optional.of(medicalRecord));

        assertThrows(IllegalStateException.class, () -> medicalRecordService.archiveRecord(mrn, "Archiving"));
    }

    @Test
    void isRecordArchived_ReturnsTrue() {
        medicalRecord.setArchived(true);
        when(medicalRecordRepository.findByMrn(mrn)).thenReturn(Optional.of(medicalRecord));

        assertTrue(medicalRecordService.isRecordArchived(mrn));
    }

    @Test
    void validateRecordNotArchived_ThrowsExceptionIfArchived() {
        medicalRecord.setArchived(true);
        when(medicalRecordRepository.findByMrn(mrn)).thenReturn(Optional.of(medicalRecord));

        assertThrows(IllegalStateException.class, () -> medicalRecordService.validateRecordNotArchived(mrn));
    }

    @Test
    void recordEmergencyAccess_Success() {
        when(patientRepository.findByMrn(mrn)).thenReturn(Optional.of(patient));
        
        EmergencyAccess access = new EmergencyAccess(mrn, "Emergency", "Doc");
        access.setId(10L);
        when(emergencyAccessRepository.save(any(EmergencyAccess.class))).thenReturn(access);

        EmergencyAccess result = medicalRecordService.recordEmergencyAccess(mrn, "Emergency", "Doc");

        assertNotNull(result);
        verify(emergencyAccessRepository).save(any(EmergencyAccess.class));
        verify(auditLogger).logEmergencyAccess(mrn, "Emergency", "Doc");
    }

    @Test
    void listEmergencyAccessLogs_Success() {
        when(patientRepository.findByMrn(mrn)).thenReturn(Optional.of(patient));
        EmergencyAccess access = new EmergencyAccess(mrn, "Emergency", "Doc");
        when(emergencyAccessRepository.findByMrn(mrn)).thenReturn(Collections.singletonList(access));

        List<EmergencyAccess> results = medicalRecordService.listEmergencyAccessLogs(mrn);

        assertEquals(1, results.size());
        verify(emergencyAccessRepository).findByMrn(mrn);
    }

    @Test
    void getAllEmergencyAccessLogs_Success() {
        EmergencyAccess access = new EmergencyAccess(mrn, "Emergency", "Doc");
        when(emergencyAccessRepository.findAll()).thenReturn(Collections.singletonList(access));

        List<EmergencyAccess> results = medicalRecordService.getAllEmergencyAccessLogs();

        assertEquals(1, results.size());
        verify(emergencyAccessRepository).findAll();
    }

    @Test
    void touchMedicalRecord_Success() {
        when(medicalRecordRepository.findByMrn(mrn)).thenReturn(Optional.of(medicalRecord));

        medicalRecordService.touchMedicalRecord(mrn);

        verify(medicalRecordRepository).save(medicalRecord);
    }
}
