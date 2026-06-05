package com.microservices.app.services;

import com.microservices.app.models.Diagnosis;

import java.util.List;
import java.util.Optional;

/**
 * Service interface for Diagnosis CRUD operations with validation.
 * Handles diagnosis management with medical record integrity checks.
 */
public interface DiagnosisService {

    /**
     * Add a new diagnosis to a patient's medical record.
     * Medical record must not be archived.
     * Clinician should be active on the patient's care team or emergency access must exist.
     *
     * @param mrn the patient's MRN
     * @param diagnosis the diagnosis to add
     * @return the created diagnosis
     * @throws IllegalArgumentException if patient, clinician, or record not found
     * @throws IllegalStateException if medical record is archived
     * @throws SecurityException if clinician is not authorized
     */
    Diagnosis addDiagnosis(String mrn, Diagnosis diagnosis);

    /**
     * List all diagnoses for a patient.
     *
     * @param mrn the patient's MRN
     * @return list of all diagnoses
     * @throws IllegalArgumentException if patient not found
     */
    List<Diagnosis> listDiagnoses(String mrn);

    /**
     * List only active diagnoses for a patient.
     *
     * @param mrn the patient's MRN
     * @return list of active diagnoses
     * @throws IllegalArgumentException if patient not found
     */
    List<Diagnosis> listActiveDiagnoses(String mrn);

    /**
     * Get a specific diagnosis by ID.
     *
     * @param diagnosisId the diagnosis ID
     * @return Optional containing the diagnosis if found
     */
    Optional<Diagnosis> getDiagnosisById(Long diagnosisId);

    /**
     * Update a diagnosis.
     * Medical record must not be archived.
     * Typically used to mark a diagnosis as inactive or add resolution reason.
     *
     * @param mrn the patient's MRN
     * @param diagnosisId the diagnosis ID
     * @param updatedDiagnosis the updated diagnosis information
     * @return the updated diagnosis
     * @throws IllegalArgumentException if patient or diagnosis not found
     * @throws IllegalStateException if medical record is archived
     */
    Diagnosis updateDiagnosis(String mrn, Long diagnosisId, Diagnosis updatedDiagnosis);

    /**
     * Mark a diagnosis as inactive.
     * Diagnosis is preserved for clinical history.
     *
     * @param mrn the patient's MRN
     * @param diagnosisId the diagnosis ID
     * @param resolutionReason the reason for marking inactive
     * @return the updated diagnosis
     * @throws IllegalArgumentException if patient or diagnosis not found
     * @throws IllegalStateException if medical record is archived
     */
    Diagnosis markDiagnosisInactive(String mrn, Long diagnosisId, String resolutionReason);

    /**
     * Delete a diagnosis (soft delete - marks as inactive).
     * Diagnoses are retained for clinical history.
     *
     * @param mrn the patient's MRN
     * @param diagnosisId the diagnosis ID
     * @throws IllegalArgumentException if patient or diagnosis not found
     * @throws IllegalStateException if medical record is archived
     */
    void deleteDiagnosis(String mrn, Long diagnosisId);

    /**
     * Validate that a diagnosis belongs to the specified patient.
     *
     * @param mrn the patient's MRN
     * @param diagnosisId the diagnosis ID
     * @throws IllegalArgumentException if diagnosis does not belong to patient
     */
    void validateDiagnosisBelongsToPatient(String mrn, Long diagnosisId);
}
