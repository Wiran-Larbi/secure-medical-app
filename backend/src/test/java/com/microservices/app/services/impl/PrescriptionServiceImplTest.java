package com.microservices.app.services.impl;

import com.microservices.app.logging.SecurityAuditLogger;
import com.microservices.app.models.Clinician;
import com.microservices.app.models.ClinicianType;
import com.microservices.app.models.MedicalRecord;
import com.microservices.app.models.Patient;
import com.microservices.app.models.Prescription;
import com.microservices.app.models.PrescriptionStatus;
import com.microservices.app.repositories.ClinicianRepository;
import com.microservices.app.repositories.MedicalRecordRepository;
import com.microservices.app.repositories.PatientRepository;
import com.microservices.app.repositories.PrescriptionRepository;
import com.microservices.app.services.CareTeamService;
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
public class PrescriptionServiceImplTest {

    @Mock
    private PrescriptionRepository prescriptionRepository;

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
    private PrescriptionServiceImpl prescriptionService;

    @Test
    void testIssuePrescription_Success() {
        Patient patient = new Patient();
        patient.setPatientId(1L);
        patient.setMrn("MRN123");

        MedicalRecord medicalRecord = new MedicalRecord();
        medicalRecord.setArchived(false);

        Clinician clinician = new Clinician();
        clinician.setClinicianId(1L);
        clinician.setType(ClinicianType.ATTENDING);

        Prescription prescription = new Prescription();
        prescription.setClinician(clinician);
        prescription.setMedicationName("Ibuprofen");

        when(patientRepository.findByMrn("MRN123")).thenReturn(Optional.of(patient));
        when(medicalRecordRepository.findByPatient(patient)).thenReturn(Optional.of(medicalRecord));
        when(clinicianRepository.findById(1L)).thenReturn(Optional.of(clinician));
        when(prescriptionRepository.save(any(Prescription.class))).thenReturn(prescription);

        Prescription issuedPrescription = prescriptionService.issuePrescription("MRN123", prescription);

        assertNotNull(issuedPrescription);
        assertEquals(PrescriptionStatus.ACTIVE, issuedPrescription.getStatus());
        verify(careTeamService, times(1)).validateClinicianAccess("MRN123", 1L);
        verify(medicalRecordRepository, times(1)).save(medicalRecord);
        verify(prescriptionRepository, times(1)).save(prescription);
    }

    @Test
    void testIssuePrescription_ArchivedMedicalRecord() {
        Patient patient = new Patient();
        patient.setMrn("MRN123");

        MedicalRecord medicalRecord = new MedicalRecord();
        medicalRecord.setArchived(true);

        when(patientRepository.findByMrn("MRN123")).thenReturn(Optional.of(patient));
        when(medicalRecordRepository.findByPatient(patient)).thenReturn(Optional.of(medicalRecord));

        IllegalStateException exception = assertThrows(IllegalStateException.class, () -> {
            prescriptionService.issuePrescription("MRN123", new Prescription());
        });

        assertEquals("Cannot issue prescription for archived medical record", exception.getMessage());
    }

    @Test
    void testIssuePrescription_InvalidPrescriber() {
        Patient patient = new Patient();
        patient.setPatientId(1L);
        patient.setMrn("MRN123");

        MedicalRecord medicalRecord = new MedicalRecord();
        medicalRecord.setArchived(false);

        Clinician clinician = new Clinician();
        clinician.setClinicianId(1L);
        clinician.setType(ClinicianType.NURSE);

        Prescription prescription = new Prescription();
        prescription.setClinician(clinician);

        when(patientRepository.findByMrn("MRN123")).thenReturn(Optional.of(patient));
        when(medicalRecordRepository.findByPatient(patient)).thenReturn(Optional.of(medicalRecord));
        when(clinicianRepository.findById(1L)).thenReturn(Optional.of(clinician));

        SecurityException exception = assertThrows(SecurityException.class, () -> {
            prescriptionService.issuePrescription("MRN123", prescription);
        });

        assertTrue(exception.getMessage().contains("Clinician type is not allowed to prescribe"));
    }

    @Test
    void testListPrescriptions() {
        Patient patient = new Patient();
        patient.setMrn("MRN123");

        Prescription prescription = new Prescription();

        when(patientRepository.findByMrn("MRN123")).thenReturn(Optional.of(patient));
        when(prescriptionRepository.findByPatient(patient)).thenReturn(Collections.singletonList(prescription));

        List<Prescription> prescriptions = prescriptionService.listPrescriptions("MRN123");

        assertEquals(1, prescriptions.size());
    }

    @Test
    void testUpdatePrescriptionStatus() {
        Patient patient = new Patient();
        patient.setPatientId(1L);
        patient.setMrn("MRN123");

        Prescription prescription = new Prescription();
        prescription.setId(1L);
        prescription.setPatient(patient);
        prescription.setStatus(PrescriptionStatus.ACTIVE);

        when(patientRepository.findByMrn("MRN123")).thenReturn(Optional.of(patient));
        when(prescriptionRepository.findById(1L)).thenReturn(Optional.of(prescription));
        when(prescriptionRepository.save(prescription)).thenReturn(prescription);

        Prescription updated = prescriptionService.updatePrescriptionStatus("MRN123", 1L, PrescriptionStatus.COMPLETED, "Done");

        assertEquals(PrescriptionStatus.COMPLETED, updated.getStatus());
        assertEquals("Done", updated.getStatusReason());
        verify(prescriptionRepository, times(1)).save(prescription);
    }

    @Test
    void testUpdatePrescriptionStatus_InvalidTransition() {
        Patient patient = new Patient();
        patient.setPatientId(1L);
        patient.setMrn("MRN123");

        Prescription prescription = new Prescription();
        prescription.setId(1L);
        prescription.setPatient(patient);
        prescription.setStatus(PrescriptionStatus.COMPLETED);

        when(patientRepository.findByMrn("MRN123")).thenReturn(Optional.of(patient));
        when(prescriptionRepository.findById(1L)).thenReturn(Optional.of(prescription));

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            prescriptionService.updatePrescriptionStatus("MRN123", 1L, PrescriptionStatus.ACTIVE, "Reactivate");
        });

        assertTrue(exception.getMessage().contains("Cannot change status from COMPLETED"));
    }
}
