package com.microservices.app.services;

import com.microservices.app.models.Consent;
import com.microservices.app.models.ConsentType;

import java.util.List;
import java.util.Optional;

/**
 * Service interface for Consent recording and revocation.
 * Handles consent management with append-only pattern for compliance.
 */
public interface ConsentService {

    /**
     * Record a new consent (granted or declined).
     * Consent records are append-only; this creates a new record.
     *
     * @param mrn the patient's MRN
     * @param consent the consent to record
     * @return the created consent record
     * @throws IllegalArgumentException if patient not found or consent data invalid
     */
    Consent recordConsent(String mrn, Consent consent);

    /**
     * List all consents for a patient.
     *
     * @param mrn the patient's MRN
     * @return list of all consent records
     * @throws IllegalArgumentException if patient not found
     */
    List<Consent> listConsents(String mrn);

    /**
     * List consents filtered by type.
     *
     * @param mrn the patient's MRN
     * @param type the consent type to filter by
     * @return list of consent records matching the type
     * @throws IllegalArgumentException if patient not found
     */
    List<Consent> listConsentsByType(String mrn, ConsentType type);

    /**
     * List only active consents for a patient.
     * Active means granted = true and revokedAt = null.
     *
     * @param mrn the patient's MRN
     * @return list of active consent records
     * @throws IllegalArgumentException if patient not found
     */
    List<Consent> listActiveConsents(String mrn);

    /**
     * List active consents filtered by type.
     *
     * @param mrn the patient's MRN
     * @param type the consent type to filter by
     * @return list of active consent records matching the type
     * @throws IllegalArgumentException if patient not found
     */
    List<Consent> listActiveConsentsByType(String mrn, ConsentType type);

    /**
     * Get a specific consent by ID.
     *
     * @param consentId the consent ID
     * @return Optional containing the consent if found
     */
    Optional<Consent> getConsentById(Long consentId);

    /**
     * Revoke a consent.
     * Sets revokedAt timestamp and revocation reason; does not delete the consent.
     * Already revoked consents cannot be revoked again.
     *
     * @param mrn the patient's MRN
     * @param consentId the consent ID
     * @param revocationReason the reason for revocation
     * @return the revoked consent
     * @throws IllegalArgumentException if patient or consent not found, or consent already revoked
     */
    Consent revokeConsent(String mrn, Long consentId, String revocationReason);

    /**
     * Check if a patient has an active consent of a specific type.
     * Used for access control validation.
     *
     * @param mrn the patient's MRN
     * @param type the consent type to check
     * @return true if active consent exists, false otherwise
     */
    boolean hasActiveConsent(String mrn, ConsentType type);

    /**
     * Validate that required consent exists for an operation.
     *
     * @param mrn the patient's MRN
     * @param type the required consent type
     * @throws SecurityException if required consent does not exist
     */
    void validateConsent(String mrn, ConsentType type);
}
