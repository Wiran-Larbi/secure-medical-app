package com.microservices.app.services;

import com.microservices.app.models.Clinician;
import com.microservices.app.models.ClinicianType;

import java.util.List;
import java.util.Optional;

/**
 * Service interface for Clinician management and search operations.
 * Handles clinician registration, profile updates, and search functionality.
 */
public interface ClinicianService {

    /**
     * Register a new clinician.
     * License number must be unique.
     *
     * @param clinician the clinician to register
     * @return the registered clinician
     * @throws IllegalArgumentException if license number already exists
     */
    Clinician registerClinician(Clinician clinician);

    /**
     * Get clinician by ID.
     *
     * @param clinicianId the clinician's internal ID
     * @return Optional containing the clinician if found
     */
    Optional<Clinician> getClinicianById(Long clinicianId);

    /**
     * Get clinician by license number.
     *
     * @param licenseNumber the clinician's license number
     * @return Optional containing the clinician if found
     */
    Optional<Clinician> getClinicianByLicenseNumber(String licenseNumber);

    /**
     * Update clinician profile information.
     * License number uniqueness must be preserved.
     *
     * @param clinicianId the clinician's ID
     * @param updatedClinician the clinician with updated information
     * @return the updated clinician
     * @throws IllegalArgumentException if clinician not found or license number conflict
     */
    Clinician updateClinician(Long clinicianId, Clinician updatedClinician);

    /**
     * Search clinicians by various criteria.
     * All parameters are optional filters.
     *
     * @param specialty filter by specialty (optional)
     * @param department filter by department (optional)
     * @param type filter by clinician type (optional)
     * @return list of clinicians matching the criteria
     */
    List<Clinician> searchClinicians(String specialty, String department, ClinicianType type);

    /**
     * Get all clinicians.
     *
     * @return list of all clinicians
     */
    List<Clinician> getAllClinicians();

    /**
     * Check if a clinician exists by ID.
     *
     * @param clinicianId the clinician's ID
     * @return true if clinician exists, false otherwise
     */
    boolean existsById(Long clinicianId);

    /**
     * Check if a license number is already in use.
     *
     * @param licenseNumber the license number to check
     * @return true if license number exists, false otherwise
     */
    boolean existsByLicenseNumber(String licenseNumber);
}
