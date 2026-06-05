package com.microservices.app.services;

import com.microservices.app.models.CareTeamAssignment;
import com.microservices.app.models.CareTeamStatus;

import java.util.List;
import java.util.Optional;

/**
 * Service interface for Care Team assignment management and access control.
 * Handles clinician-patient assignments and validates care team membership for PHI access.
 */
public interface CareTeamService {

    /**
     * Assign a clinician to a patient's care team.
     * A clinician should not be assigned twice as an active member with the same role.
     *
     * @param mrn the patient's MRN
     * @param clinicianId the clinician's ID
     * @param role the role of the clinician (e.g., "PRIMARY_PHYSICIAN", "CONSULTING_SPECIALIST")
     * @param reason the reason for assignment
     * @return the created care team assignment
     * @throws IllegalArgumentException if patient or clinician not found, or duplicate active assignment
     */
    CareTeamAssignment assignClinicianToPatient(String mrn, Long clinicianId, String role, String reason);

    /**
     * List all care team members for a patient.
     *
     * @param mrn the patient's MRN
     * @return list of care team assignments
     * @throws IllegalArgumentException if patient not found
     */
    List<CareTeamAssignment> listPatientCareTeam(String mrn);

    /**
     * List all active care team members for a patient.
     *
     * @param mrn the patient's MRN
     * @return list of active care team assignments
     * @throws IllegalArgumentException if patient not found
     */
    List<CareTeamAssignment> listActiveCareTeam(String mrn);

    /**
     * List all patients assigned to a clinician.
     *
     * @param clinicianId the clinician's ID
     * @return list of care team assignments
     * @throws IllegalArgumentException if clinician not found
     */
    List<CareTeamAssignment> listClinicianPatients(Long clinicianId);

    /**
     * List all active patients assigned to a clinician.
     *
     * @param clinicianId the clinician's ID
     * @return list of active care team assignments
     * @throws IllegalArgumentException if clinician not found
     */
    List<CareTeamAssignment> listActiveClinicianPatients(Long clinicianId);

    /**
     * Get a specific care team assignment.
     *
     * @param assignmentId the assignment ID
     * @return Optional containing the assignment if found
     */
    Optional<CareTeamAssignment> getAssignment(Long assignmentId);

    /**
     * Deactivate a care team assignment.
     * Assignment is not deleted; status is set to INACTIVE and deactivatedAt is set.
     *
     * @param mrn the patient's MRN
     * @param assignmentId the assignment ID
     * @param reason the reason for deactivation
     * @return the deactivated assignment
     * @throws IllegalArgumentException if patient or assignment not found
     */
    CareTeamAssignment deactivateAssignment(String mrn, Long assignmentId, String reason);

    /**
     * Check if a clinician is an active member of a patient's care team.
     * Used for access control validation.
     *
     * @param mrn the patient's MRN
     * @param clinicianId the clinician's ID
     * @return true if clinician is active on care team, false otherwise
     */
    boolean isClinicianOnActiveCareTeam(String mrn, Long clinicianId);

    /**
     * Check if a clinician has any active assignment with a patient.
     *
     * @param patientId the patient's internal ID
     * @param clinicianId the clinician's ID
     * @return true if active assignment exists, false otherwise
     */
    boolean hasActiveAssignment(Long patientId, Long clinicianId);

    /**
     * Validate that a clinician can access a patient's PHI.
     * Checks active care team membership.
     *
     * @param mrn the patient's MRN
     * @param clinicianId the clinician's ID
     * @throws SecurityException if clinician is not authorized to access patient data
     */
    void validateClinicianAccess(String mrn, Long clinicianId);
}
