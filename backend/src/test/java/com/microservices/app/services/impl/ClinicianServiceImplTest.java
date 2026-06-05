package com.microservices.app.services.impl;

import com.microservices.app.logging.SecurityAuditLogger;
import com.microservices.app.models.Clinician;
import com.microservices.app.models.ClinicianType;
import com.microservices.app.repositories.ClinicianRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ClinicianServiceImplTest {

    @Mock
    private ClinicianRepository clinicianRepository;

    @Mock
    private SecurityAuditLogger auditLogger;

    @InjectMocks
    private ClinicianServiceImpl clinicianService;

    private Clinician testClinician;

    @BeforeEach
    void setUp() {
        testClinician = new Clinician();
        testClinician.setClinicianId(1L);
        testClinician.setFirstName("John");
        testClinician.setLastName("Doe");
        testClinician.setLicenseNumber("LIC123");
        testClinician.setSpecialty("Cardiology");
        testClinician.setDepartment("Heart Center");
        testClinician.setType(ClinicianType.ATTENDING);
    }

    @Test
    void registerClinician_Success() {
        when(clinicianRepository.existsByLicenseNumber("LIC123")).thenReturn(false);
        when(clinicianRepository.save(any(Clinician.class))).thenReturn(testClinician);

        Clinician result = clinicianService.registerClinician(testClinician);

        assertNotNull(result);
        assertEquals("LIC123", result.getLicenseNumber());
        verify(clinicianRepository).existsByLicenseNumber("LIC123");
        verify(clinicianRepository).save(testClinician);
        verify(auditLogger).logClinicianRegistered(1L, "LIC123");
    }

    @Test
    void registerClinician_LicenseExists_ThrowsException() {
        when(clinicianRepository.existsByLicenseNumber("LIC123")).thenReturn(true);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> clinicianService.registerClinician(testClinician));

        assertTrue(exception.getMessage().contains("License number already exists"));
        verify(clinicianRepository).existsByLicenseNumber("LIC123");
        verify(clinicianRepository, never()).save(any(Clinician.class));
        verify(auditLogger, never()).logClinicianRegistered(any(), any());
    }

    @Test
    void getClinicianById_Success() {
        when(clinicianRepository.findById(1L)).thenReturn(Optional.of(testClinician));

        Optional<Clinician> result = clinicianService.getClinicianById(1L);

        assertTrue(result.isPresent());
        assertEquals(1L, result.get().getClinicianId());
        verify(clinicianRepository).findById(1L);
    }

    @Test
    void getClinicianByLicenseNumber_Success() {
        when(clinicianRepository.findByLicenseNumber("LIC123")).thenReturn(Optional.of(testClinician));

        Optional<Clinician> result = clinicianService.getClinicianByLicenseNumber("LIC123");

        assertTrue(result.isPresent());
        assertEquals("LIC123", result.get().getLicenseNumber());
        verify(clinicianRepository).findByLicenseNumber("LIC123");
    }

    @Test
    void updateClinician_Success() {
        Clinician updatedClinician = new Clinician();
        updatedClinician.setFirstName("Jane");
        updatedClinician.setLastName("Doe");
        updatedClinician.setLicenseNumber("LIC123"); // Same license
        updatedClinician.setSpecialty("Neurology");
        updatedClinician.setDepartment("Brain Center");
        updatedClinician.setType(ClinicianType.NURSE);

        when(clinicianRepository.findById(1L)).thenReturn(Optional.of(testClinician));
        when(clinicianRepository.save(any(Clinician.class))).thenReturn(testClinician); // testClinician is mutated in the service

        Clinician result = clinicianService.updateClinician(1L, updatedClinician);

        assertNotNull(result);
        assertEquals("Jane", testClinician.getFirstName());
        assertEquals("Neurology", testClinician.getSpecialty());
        verify(clinicianRepository).findById(1L);
        verify(clinicianRepository).save(testClinician);
        verify(auditLogger).logClinicianUpdated(1L, "LIC123");
    }

    @Test
    void updateClinician_DifferentLicenseNumberExists_ThrowsException() {
        Clinician updatedClinician = new Clinician();
        updatedClinician.setLicenseNumber("LIC456");

        when(clinicianRepository.findById(1L)).thenReturn(Optional.of(testClinician));
        when(clinicianRepository.existsByLicenseNumber("LIC456")).thenReturn(true);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> clinicianService.updateClinician(1L, updatedClinician));

        assertTrue(exception.getMessage().contains("License number already exists"));
        verify(clinicianRepository).findById(1L);
        verify(clinicianRepository).existsByLicenseNumber("LIC456");
        verify(clinicianRepository, never()).save(any(Clinician.class));
    }

    @Test
    void updateClinician_NotFound_ThrowsException() {
        when(clinicianRepository.findById(1L)).thenReturn(Optional.empty());

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> clinicianService.updateClinician(1L, testClinician));

        assertTrue(exception.getMessage().contains("Clinician not found with ID"));
        verify(clinicianRepository).findById(1L);
        verify(clinicianRepository, never()).save(any(Clinician.class));
    }

    @Test
    void searchClinicians_Success() {
        Clinician c2 = new Clinician();
        c2.setClinicianId(2L);
        c2.setSpecialty("Cardiology");
        c2.setDepartment("Heart Center");
        c2.setType(ClinicianType.NURSE);

        when(clinicianRepository.findAll()).thenReturn(Arrays.asList(testClinician, c2));

        List<Clinician> results = clinicianService.searchClinicians("Cardiology", null, ClinicianType.ATTENDING);

        assertEquals(1, results.size());
        assertEquals(1L, results.get(0).getClinicianId());
    }

    @Test
    void getAllClinicians_Success() {
        when(clinicianRepository.findAll()).thenReturn(Arrays.asList(testClinician));

        List<Clinician> results = clinicianService.getAllClinicians();

        assertEquals(1, results.size());
        verify(clinicianRepository).findAll();
    }

    @Test
    void existsById_Success() {
        when(clinicianRepository.existsById(1L)).thenReturn(true);

        boolean result = clinicianService.existsById(1L);

        assertTrue(result);
        verify(clinicianRepository).existsById(1L);
    }

    @Test
    void existsByLicenseNumber_Success() {
        when(clinicianRepository.existsByLicenseNumber("LIC123")).thenReturn(true);

        boolean result = clinicianService.existsByLicenseNumber("LIC123");

        assertTrue(result);
        verify(clinicianRepository).existsByLicenseNumber("LIC123");
    }
}
