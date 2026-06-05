package com.microservices.app.services.impl;

import com.microservices.app.logging.SecurityAuditLogger;
import com.microservices.app.models.Consent;
import com.microservices.app.models.ConsentType;
import com.microservices.app.models.Patient;
import com.microservices.app.repositories.ConsentRepository;
import com.microservices.app.repositories.PatientRepository;
import com.microservices.app.services.ConsentService;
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
public class ConsentServiceImpl implements ConsentService {

    private final ConsentRepository consentRepository;
    private final PatientRepository patientRepository;
    private final SecurityAuditLogger auditLogger;

    @Override
    public Consent recordConsent(String mrn, Consent consent) {
        log.info("Recording consent for patient MRN: {}, type: {}", mrn, consent.getType());
        
        Patient patient = patientRepository.findByMrn(mrn)
                .orElseThrow(() -> new IllegalArgumentException("Patient not found with MRN: " + mrn));

        // Validate consent data
        if (consent.getType() == null) {
            throw new IllegalArgumentException("Consent type is required");
        }

        // Set patient and ensure grantedAt is set
        consent.setPatient(patient);
        if (consent.getGrantedAt() == null) {
            consent.setGrantedAt(Instant.now());
        }

        Consent saved = consentRepository.save(consent);
        
        // Audit log
        auditLogger.logConsentRecorded(mrn, consent.getType().name(), consent.isGranted());
        log.info("Consent recorded successfully: ID={}, MRN={}, Type={}, Granted={}", 
                saved.getConsentId(), mrn, consent.getType(), consent.isGranted());
        
        return saved;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Consent> listConsents(String mrn) {
        log.debug("Listing all consents for MRN: {}", mrn);
        
        Patient patient = patientRepository.findByMrn(mrn)
                .orElseThrow(() -> new IllegalArgumentException("Patient not found with MRN: " + mrn));
        
        return patient.getConsents();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Consent> listConsentsByType(String mrn, ConsentType type) {
        log.debug("Listing consents for MRN: {}, type: {}", mrn, type);
        
        Patient patient = patientRepository.findByMrn(mrn)
                .orElseThrow(() -> new IllegalArgumentException("Patient not found with MRN: " + mrn));
        
        return patient.getConsents().stream()
                .filter(c -> c.getType() == type)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Consent> listActiveConsents(String mrn) {
        log.debug("Listing active consents for MRN: {}", mrn);
        
        Patient patient = patientRepository.findByMrn(mrn)
                .orElseThrow(() -> new IllegalArgumentException("Patient not found with MRN: " + mrn));
        
        return patient.getConsents().stream()
                .filter(c -> c.isGranted() && c.getRevokedAt() == null)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Consent> listActiveConsentsByType(String mrn, ConsentType type) {
        log.debug("Listing active consents for MRN: {}, type: {}", mrn, type);
        
        Patient patient = patientRepository.findByMrn(mrn)
                .orElseThrow(() -> new IllegalArgumentException("Patient not found with MRN: " + mrn));
        
        return patient.getConsents().stream()
                .filter(c -> c.getType() == type && c.isGranted() && c.getRevokedAt() == null)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Consent> getConsentById(Long consentId) {
        log.debug("Getting consent by ID: {}", consentId);
        return consentRepository.findById(consentId);
    }

    @Override
    public Consent revokeConsent(String mrn, Long consentId, String revocationReason) {
        log.info("Revoking consent: ID={}, MRN={}", consentId, mrn);
        
        // Validate patient exists
        Patient patient = patientRepository.findByMrn(mrn)
                .orElseThrow(() -> new IllegalArgumentException("Patient not found with MRN: " + mrn));

        // Get consent
        Consent consent = consentRepository.findById(consentId)
                .orElseThrow(() -> new IllegalArgumentException("Consent not found with ID: " + consentId));

        // Validate consent belongs to patient
        if (!consent.getPatient().getPatientId().equals(patient.getPatientId())) {
            throw new IllegalArgumentException("Consent does not belong to patient with MRN: " + mrn);
        }

        // Check if already revoked
        if (consent.getRevokedAt() != null) {
            throw new IllegalArgumentException("Consent is already revoked");
        }

        // Revoke consent (append-only pattern - don't delete)
        consent.setRevokedAt(Instant.now());
        consent.setRevocationReason(revocationReason);
        
        Consent saved = consentRepository.save(consent);
        
        // Audit log
        auditLogger.logConsentRevoked(mrn, consent.getType().name(), revocationReason);
        log.info("Consent revoked successfully: ID={}, MRN={}", consentId, mrn);
        
        return saved;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean hasActiveConsent(String mrn, ConsentType type) {
        log.debug("Checking active consent for MRN: {}, type: {}", mrn, type);
        
        try {
            List<Consent> activeConsents = listActiveConsentsByType(mrn, type);
            return !activeConsents.isEmpty();
        } catch (IllegalArgumentException e) {
            log.warn("Patient not found when checking consent: {}", mrn);
            return false;
        }
    }

    @Override
    public void validateConsent(String mrn, ConsentType type) {
        if (!hasActiveConsent(mrn, type)) {
            throw new SecurityException("Required consent not found: " + type + " for patient: " + mrn);
        }
    }
}
