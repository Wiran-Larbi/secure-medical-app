package com.microservices.app.services;

import com.microservices.app.models.EmergencyAccess;
import com.microservices.app.models.MedicalRecord;
import com.microservices.app.models.RecordStatus;

import java.util.List;
import java.util.Optional;

/**
 * Service interface for Medical Record status management, archival, and emergency access.
 * Handles medical record lifecycle and exceptional access scenarios.
 */
public interface MedicalRecordService {

    /**
     * Get medical record by patient MRN.
     *
     * @param mrn the patient's MRN
     * @return Optional containing the medical record if found
     */
    Optional<MedicalRecord> getMedicalRecordByMrn(String mrn);

    /**
     * Get medical record by patient ID.
     *
     * @param patientId the patient's internal ID
     * @return Optional containing the medical record if found
     */
    Optional<MedicalRecord> getMedicalRecordByPatientId(Long patientId);

    /**
     * Update medical record status.
     * Status transitions must be valid (e.g., ACTIVE -> TRANSFERRED, ACTIVE -> INACTIVE).
     *
     * @param mrn the patient's MRN
     * @param newStatus the new status
     * @param reason the reason for status change
     * @return the updated medical record
     * @throws IllegalArgumentException if patient or record not found, or invalid status transition
     */
    MedicalRecord updateRecordStatus(String mrn, RecordStatus newStatus, String reason);

    /**
     * Archive a medical record.
     * Archived records become read-only; no new clinical content can be added.
     *
     * @param mrn the patient's MRN
     * @param reason the reason for archival
     * @return the archived medical record
     * @throws IllegalArgumentException if patient or record not found
     */
    MedicalRecord archiveRecord(String mrn, String reason);

    /**
     * Check if a medical record is archived.
     *
     * @param mrn the patient's MRN
     * @return true if record is archived, false otherwise
     * @throws IllegalArgumentException if patient or record not found
     */
    boolean isRecordArchived(String mrn);

    /**
     * Validate that a medical record is not archived before allowing write operations.
     *
     * @param mrn the patient's MRN
     * @throws IllegalStateException if record is archived
     * @throws IllegalArgumentException if patient or record not found
     */
    void validateRecordNotArchived(String mrn);

    /**
     * Record emergency access to a patient's medical record.
     * Used when normal consent/care-team rules cannot be satisfied in an emergency.
     * Must be strongly audit logged.
     *
     * @param mrn the patient's MRN
     * @param reason the reason for emergency access
     * @param accessedBy the username or identifier of who accessed the record
     * @return the emergency access log entry
     * @throws IllegalArgumentException if patient or record not found, or reason is blank
     */
    EmergencyAccess recordEmergencyAccess(String mrn, String reason, String accessedBy);

    /**
     * List all emergency access logs for a patient.
     *
     * @param mrn the patient's MRN
     * @return list of emergency access logs
     * @throws IllegalArgumentException if patient not found
     */
    List<EmergencyAccess> listEmergencyAccessLogs(String mrn);

    /**
     * Get all emergency access logs (admin function).
     *
     * @return list of all emergency access logs
     */
    List<EmergencyAccess> getAllEmergencyAccessLogs();

    /**
     * Update the lastUpdatedAt timestamp of a medical record.
     * Called when clinical content is added or modified.
     *
     * @param mrn the patient's MRN
     */
    void touchMedicalRecord(String mrn);
}
