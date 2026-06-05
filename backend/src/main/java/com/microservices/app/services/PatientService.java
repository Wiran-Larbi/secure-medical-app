package com.microservices.app.services;

import com.microservices.app.models.EmergencyContact;
import com.microservices.app.models.InsurancePolicy;
import com.microservices.app.models.Patient;

import java.util.List;
import java.util.Optional;

/**
 * Service interface for Patient profile management and insurance operations.
 * Handles patient registration, demographic updates, emergency contacts, and insurance policies.
 */
public interface PatientService {

    /**
     * Register a new patient with demographic information and at least one emergency contact.
     * Automatically creates a MedicalRecord for the patient.
     *
     * @param patient the patient to register
     * @param emergencyContacts list of emergency contacts (at least one required)
     * @return the registered patient with generated MRN
     * @throws IllegalArgumentException if MRN already exists or emergency contacts list is empty
     */
    Patient registerPatient(Patient patient, List<EmergencyContact> emergencyContacts);

    /**
     * Get patient profile by MRN.
     *
     * @param mrn the patient's Medical Record Number
     * @return Optional containing the patient if found
     */
    Optional<Patient> getPatientByMrn(String mrn);

    /**
     * Get patient profile by patient ID.
     *
     * @param patientId the patient's internal ID
     * @return Optional containing the patient if found
     */
    Optional<Patient> getPatientById(Long patientId);

    /**
     * Update patient demographic information.
     * MRN cannot be changed through this method.
     *
     * @param mrn the patient's MRN
     * @param updatedPatient the patient with updated information
     * @return the updated patient
     * @throws IllegalArgumentException if patient not found
     */
    Patient updatePatientDemographics(String mrn, Patient updatedPatient);

    /**
     * List all emergency contacts for a patient.
     *
     * @param mrn the patient's MRN
     * @return list of emergency contacts
     * @throws IllegalArgumentException if patient not found
     */
    List<EmergencyContact> listEmergencyContacts(String mrn);

    /**
     * Add an emergency contact to a patient.
     *
     * @param mrn the patient's MRN
     * @param emergencyContact the emergency contact to add
     * @return the created emergency contact
     * @throws IllegalArgumentException if patient not found or contact data invalid
     */
    EmergencyContact addEmergencyContact(String mrn, EmergencyContact emergencyContact);

    /**
     * Update an existing emergency contact.
     *
     * @param mrn the patient's MRN
     * @param contactId the emergency contact ID
     * @param updatedContact the updated contact information
     * @return the updated emergency contact
     * @throws IllegalArgumentException if patient or contact not found
     */
    EmergencyContact updateEmergencyContact(String mrn, Long contactId, EmergencyContact updatedContact);

    /**
     * Delete an emergency contact.
     * Cannot delete if it's the last emergency contact for the patient.
     *
     * @param mrn the patient's MRN
     * @param contactId the emergency contact ID
     * @throws IllegalArgumentException if patient or contact not found, or if it's the last contact
     */
    void deleteEmergencyContact(String mrn, Long contactId);

    /**
     * List all insurance policies for a patient.
     *
     * @param mrn the patient's MRN
     * @return list of insurance policies
     * @throws IllegalArgumentException if patient not found
     */
    List<InsurancePolicy> listInsurancePolicies(String mrn);

    /**
     * Add an insurance policy to a patient.
     * If marked as primary, existing primary policy will be set to non-primary.
     *
     * @param mrn the patient's MRN
     * @param insurancePolicy the insurance policy to add
     * @return the created insurance policy
     * @throws IllegalArgumentException if patient not found or policy data invalid
     */
    InsurancePolicy addInsurancePolicy(String mrn, InsurancePolicy insurancePolicy);

    /**
     * Update an existing insurance policy.
     * If marked as primary, all other policies become non-primary.
     *
     * @param mrn the patient's MRN
     * @param policyId the insurance policy ID
     * @param updatedPolicy the updated policy information
     * @return the updated insurance policy
     * @throws IllegalArgumentException if patient or policy not found
     */
    InsurancePolicy updateInsurancePolicy(String mrn, Long policyId, InsurancePolicy updatedPolicy);

    /**
     * Delete an insurance policy.
     *
     * @param mrn the patient's MRN
     * @param policyId the insurance policy ID
     * @throws IllegalArgumentException if patient or policy not found
     */
    void deleteInsurancePolicy(String mrn, Long policyId);
}
