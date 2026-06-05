package com.microservices.app.services.impl;

import com.microservices.app.logging.SecurityAuditLogger;
import com.microservices.app.models.CareTeamAssignment;
import com.microservices.app.models.CareTeamStatus;
import com.microservices.app.models.Clinician;
import com.microservices.app.models.Patient;
import com.microservices.app.repositories.CareTeamAssignmentRepository;
import com.microservices.app.repositories.ClinicianRepository;
import com.microservices.app.repositories.PatientRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CareTeamServiceImplTest {

    @Mock
    private CareTeamAssignmentRepository careTeamAssignmentRepository;
    @Mock
    private PatientRepository patientRepository;
    @Mock
    private ClinicianRepository clinicianRepository;
    @Mock
    private SecurityAuditLogger auditLogger;

    @InjectMocks
    private CareTeamServiceImpl careTeamService;

    private Patient patient;
    private Clinician clinician;
    private CareTeamAssignment assignment;

    @BeforeEach
    void setUp() {
        patient = new Patient();
        patient.setPatientId(1L);
        patient.setMrn("MRN123");

        clinician = new Clinician();
        clinician.setClinicianId(1L);

        assignment = new CareTeamAssignment();
        assignment.setAssignmentId(1L);
        assignment.setPatient(patient);
        assignment.setClinician(clinician);
        assignment.setRole("Primary Care Physician");
        assignment.setStatus(CareTeamStatus.ACTIVE);
    }

    @Test
    void assignClinicianToPatient_Success() {
        when(patientRepository.findByMrn("MRN123")).thenReturn(Optional.of(patient));
        when(clinicianRepository.findById(1L)).thenReturn(Optional.of(clinician));
        when(careTeamAssignmentRepository.existsByPatientAndClinicianAndStatus(patient, clinician, CareTeamStatus.ACTIVE))
                .thenReturn(false);
        when(careTeamAssignmentRepository.save(any(CareTeamAssignment.class))).thenReturn(assignment);

        CareTeamAssignment saved = careTeamService.assignClinicianToPatient("MRN123", 1L, "Primary Care Physician", "Initial Assignment");

        assertNotNull(saved);
        assertEquals(CareTeamStatus.ACTIVE, saved.getStatus());
        verify(auditLogger).logCareTeamAssignment("MRN123", 1L, "Primary Care Physician");
    }

    @Test
    void assignClinicianToPatient_DuplicateRole_ThrowsException() {
        when(patientRepository.findByMrn("MRN123")).thenReturn(Optional.of(patient));
        when(clinicianRepository.findById(1L)).thenReturn(Optional.of(clinician));
        when(careTeamAssignmentRepository.existsByPatientAndClinicianAndStatus(patient, clinician, CareTeamStatus.ACTIVE))
                .thenReturn(true);
        when(careTeamAssignmentRepository.findByPatient(patient)).thenReturn(List.of(assignment));

        assertThrows(IllegalArgumentException.class, () -> 
            careTeamService.assignClinicianToPatient("MRN123", 1L, "Primary Care Physician", "Initial Assignment")
        );
    }

    @Test
    void listPatientCareTeam_Success() {
        when(patientRepository.findByMrn("MRN123")).thenReturn(Optional.of(patient));
        when(careTeamAssignmentRepository.findByPatient(patient)).thenReturn(List.of(assignment));

        List<CareTeamAssignment> results = careTeamService.listPatientCareTeam("MRN123");

        assertFalse(results.isEmpty());
        assertEquals(1, results.size());
    }

    @Test
    void deactivateAssignment_Success() {
        when(patientRepository.findByMrn("MRN123")).thenReturn(Optional.of(patient));
        when(careTeamAssignmentRepository.findById(1L)).thenReturn(Optional.of(assignment));
        when(careTeamAssignmentRepository.save(any(CareTeamAssignment.class))).thenReturn(assignment);

        CareTeamAssignment deactivated = careTeamService.deactivateAssignment("MRN123", 1L, "Patient changed doctor");

        assertEquals(CareTeamStatus.INACTIVE, deactivated.getStatus());
        verify(auditLogger).logCareTeamDeactivation("MRN123", 1L, "Patient changed doctor");
    }

    @Test
    void isClinicianOnActiveCareTeam_ReturnsTrue() {
        when(patientRepository.findByMrn("MRN123")).thenReturn(Optional.of(patient));
        when(clinicianRepository.findById(1L)).thenReturn(Optional.of(clinician));
        when(careTeamAssignmentRepository.existsByPatientAndClinicianAndStatus(patient, clinician, CareTeamStatus.ACTIVE))
                .thenReturn(true);

        boolean isActive = careTeamService.isClinicianOnActiveCareTeam("MRN123", 1L);

        assertTrue(isActive);
    }

    @Test
    void validateClinicianAccess_Success() {
        when(patientRepository.findByMrn("MRN123")).thenReturn(Optional.of(patient));
        when(clinicianRepository.findById(1L)).thenReturn(Optional.of(clinician));
        when(careTeamAssignmentRepository.existsByPatientAndClinicianAndStatus(patient, clinician, CareTeamStatus.ACTIVE))
                .thenReturn(true);

        assertDoesNotThrow(() -> careTeamService.validateClinicianAccess("MRN123", 1L));
    }

    @Test
    void validateClinicianAccess_ThrowsSecurityException() {
        when(patientRepository.findByMrn("MRN123")).thenReturn(Optional.of(patient));
        when(clinicianRepository.findById(1L)).thenReturn(Optional.of(clinician));
        when(careTeamAssignmentRepository.existsByPatientAndClinicianAndStatus(patient, clinician, CareTeamStatus.ACTIVE))
                .thenReturn(false);

        assertThrows(SecurityException.class, () -> careTeamService.validateClinicianAccess("MRN123", 1L));
    }
}
