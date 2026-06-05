package com.microservices.app.services.impl;

import com.microservices.app.logging.SecurityAuditLogger;
import com.microservices.app.models.Consent;
import com.microservices.app.models.ConsentType;
import com.microservices.app.models.Patient;
import com.microservices.app.repositories.ConsentRepository;
import com.microservices.app.repositories.PatientRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ConsentServiceImplTest {

    @Mock
    private ConsentRepository consentRepository;

    @Mock
    private PatientRepository patientRepository;

    @Mock
    private SecurityAuditLogger auditLogger;

    @InjectMocks
    private ConsentServiceImpl consentService;

    private Patient patient;
    private Consent consent;
    private final String MRN = "MRN123";

    @BeforeEach
    void setUp() {
        patient = new Patient();
        patient.setPatientId(1L);
        patient.setMrn(MRN);

        consent = new Consent();
        consent.setConsentId(1L);
        consent.setType(ConsentType.TREATMENT);
        consent.setGranted(true);
        consent.setPatient(patient);
        consent.setGrantedAt(Instant.now());

        List<Consent> consents = new ArrayList<>();
        consents.add(consent);
        patient.setConsents(consents);
    }

    @Test
    void recordConsent_Success() {
        when(patientRepository.findByMrn(MRN)).thenReturn(Optional.of(patient));
        when(consentRepository.save(any(Consent.class))).thenReturn(consent);

        Consent result = consentService.recordConsent(MRN, consent);

        assertNotNull(result);
        assertEquals(ConsentType.TREATMENT, result.getType());
        assertTrue(result.isGranted());
        assertEquals(patient, result.getPatient());
        verify(auditLogger).logConsentRecorded(MRN, ConsentType.TREATMENT.name(), true);
    }

    @Test
    void recordConsent_PatientNotFound() {
        when(patientRepository.findByMrn(MRN)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> consentService.recordConsent(MRN, consent));
        verify(consentRepository, never()).save(any());
    }

    @Test
    void listConsents_Success() {
        when(patientRepository.findByMrn(MRN)).thenReturn(Optional.of(patient));

        List<Consent> result = consentService.listConsents(MRN);

        assertEquals(1, result.size());
        assertEquals(consent, result.get(0));
    }

    @Test
    void listConsentsByType_Success() {
        when(patientRepository.findByMrn(MRN)).thenReturn(Optional.of(patient));

        List<Consent> result = consentService.listConsentsByType(MRN, ConsentType.TREATMENT);

        assertEquals(1, result.size());
        assertEquals(consent, result.get(0));

        List<Consent> emptyResult = consentService.listConsentsByType(MRN, ConsentType.RESEARCH);
        assertTrue(emptyResult.isEmpty());
    }

    @Test
    void listActiveConsents_Success() {
        when(patientRepository.findByMrn(MRN)).thenReturn(Optional.of(patient));

        List<Consent> result = consentService.listActiveConsents(MRN);

        assertEquals(1, result.size());
        
        Consent revokedConsent = new Consent();
        revokedConsent.setGranted(true);
        revokedConsent.setRevokedAt(Instant.now());
        patient.getConsents().add(revokedConsent);

        result = consentService.listActiveConsents(MRN);
        assertEquals(1, result.size()); // Revoked should not be included
    }

    @Test
    void listActiveConsentsByType_Success() {
        when(patientRepository.findByMrn(MRN)).thenReturn(Optional.of(patient));

        List<Consent> result = consentService.listActiveConsentsByType(MRN, ConsentType.TREATMENT);
        assertEquals(1, result.size());
    }

    @Test
    void getConsentById_Success() {
        when(consentRepository.findById(1L)).thenReturn(Optional.of(consent));

        Optional<Consent> result = consentService.getConsentById(1L);

        assertTrue(result.isPresent());
        assertEquals(consent, result.get());
    }

    @Test
    void revokeConsent_Success() {
        when(patientRepository.findByMrn(MRN)).thenReturn(Optional.of(patient));
        when(consentRepository.findById(1L)).thenReturn(Optional.of(consent));
        when(consentRepository.save(any(Consent.class))).thenReturn(consent);

        Consent result = consentService.revokeConsent(MRN, 1L, "Patient request");

        assertNotNull(result.getRevokedAt());
        assertEquals("Patient request", result.getRevocationReason());
        verify(auditLogger).logConsentRevoked(MRN, ConsentType.TREATMENT.name(), "Patient request");
    }

    @Test
    void revokeConsent_AlreadyRevoked() {
        consent.setRevokedAt(Instant.now());
        when(patientRepository.findByMrn(MRN)).thenReturn(Optional.of(patient));
        when(consentRepository.findById(1L)).thenReturn(Optional.of(consent));

        assertThrows(IllegalArgumentException.class, () -> consentService.revokeConsent(MRN, 1L, "Reason"));
        verify(consentRepository, never()).save(any());
    }

    @Test
    void hasActiveConsent_True() {
        when(patientRepository.findByMrn(MRN)).thenReturn(Optional.of(patient));
        assertTrue(consentService.hasActiveConsent(MRN, ConsentType.TREATMENT));
    }

    @Test
    void validateConsent_Success() {
        when(patientRepository.findByMrn(MRN)).thenReturn(Optional.of(patient));
        assertDoesNotThrow(() -> consentService.validateConsent(MRN, ConsentType.TREATMENT));
    }

    @Test
    void validateConsent_ThrowsException() {
        when(patientRepository.findByMrn(MRN)).thenReturn(Optional.of(patient));
        assertThrows(SecurityException.class, () -> consentService.validateConsent(MRN, ConsentType.RESEARCH));
    }
}
