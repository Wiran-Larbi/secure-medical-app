package com.microservices.app.services;

import com.microservices.app.models.Prescription;
import com.microservices.app.models.PrescriptionStatus;

import java.util.List;
import java.util.Optional;

/**
 * Service interface for Prescription prescribing, renewal, and status management.
 * Handles medication prescriptions with renewal chain tracking.
 */
public interface PrescriptionService {

    /**
     * Issue a new prescription.
     * Medical record must not be archived.
     * Clinician must be allowed to prescribe.
     * New prescriptions start as ACTIVE unless explicitly held.
     *
     * @param mrn the patient's MRN
     * @param prescription the prescription to issue
     * @return the created prescription
     * @throws IllegalArgumentException if patient, clinician, or record not found
     * @throws IllegalStateException if medical record is archived
     * @throws SecurityException if clinician is not authorized to prescribe
     */
    Prescription issuePrescription(String mrn, Prescription prescription);

    /**
     * List all prescriptions for a patient.
     *
     * @param mrn the patient's MRN
     * @return list of all prescriptions
     * @throws IllegalArgumentException if patient not found
     */
    List<Prescription> listPrescriptions(String mrn);

    /**
     * List prescriptions filtered by status.
     *
     * @param mrn the patient's MRN
     * @param status the prescription status to filter by
     * @return list of prescriptions matching the status
     * @throws IllegalArgumentException if patient not found
     */
    List<Prescription> listPrescriptionsByStatus(String mrn, PrescriptionStatus status);

    /**
     * Get a specific prescription by ID.
     *
     * @param mrn the patient's MRN
     * @param prescriptionId the prescription ID
     * @return Optional containing the prescription if found
     * @throws IllegalArgumentException if prescription does not belong to patient
     */
    Optional<Prescription> getPrescriptionById(String mrn, Long prescriptionId);

    /**
     * Update prescription status.
     * Valid status transitions must be enforced.
     * Prescription is never deleted; status changes preserve history.
     *
     * @param mrn the patient's MRN
     * @param prescriptionId the prescription ID
     * @param newStatus the new status
     * @param statusReason the reason for status change
     * @return the updated prescription
     * @throws IllegalArgumentException if patient or prescription not found, or invalid status transition
     */
    Prescription updatePrescriptionStatus(String mrn, Long prescriptionId, 
                                         PrescriptionStatus newStatus, String statusReason);

    /**
     * Renew a prescription.
     * Creates a new prescription linked to the original.
     * Clinician must be allowed to prescribe.
     *
     * @param mrn the patient's MRN
     * @param originalPrescriptionId the ID of the prescription to renew
     * @param renewedPrescription the new prescription with renewal details
     * @return the new prescription
     * @throws IllegalArgumentException if patient, original prescription, or clinician not found
     * @throws SecurityException if clinician is not authorized to prescribe
     */
    Prescription renewPrescription(String mrn, Long originalPrescriptionId, Prescription renewedPrescription);

    /**
     * Get the renewal chain for a prescription.
     * Returns all prescriptions that were renewed from the original.
     *
     * @param prescriptionId the original prescription ID
     * @return list of renewed prescriptions
     */
    List<Prescription> getRenewalChain(Long prescriptionId);

    /**
     * Validate that a prescription belongs to the specified patient.
     *
     * @param mrn the patient's MRN
     * @param prescriptionId the prescription ID
     * @throws IllegalArgumentException if prescription does not belong to patient
     */
    void validatePrescriptionBelongsToPatient(String mrn, Long prescriptionId);
}
