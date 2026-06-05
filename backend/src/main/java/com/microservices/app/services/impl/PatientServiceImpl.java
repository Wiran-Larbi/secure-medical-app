package com.microservices.app.services.impl;

import com.microservices.app.logging.SecurityAuditLogger;
import com.microservices.app.models.EmergencyContact;
import com.microservices.app.models.InsurancePolicy;
import com.microservices.app.models.MedicalRecord;
import com.microservices.app.models.Patient;
import com.microservices.app.repositories.EmergencyContactRepository;
import com.microservices.app.repositories.InsurancePolicyRepository;
import com.microservices.app.repositories.MedicalRecordRepository;
import com.microservices.app.repositories.PatientRepository;
import com.microservices.app.services.PatientService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class PatientServiceImpl implements PatientService {

    private final PatientRepository patientRepository;
    private final EmergencyContactRepository emergencyContactRepository;
    private final InsurancePolicyRepository insurancePolicyRepository;
    private final MedicalRecordRepository medicalRecordRepository;
    private final SecurityAuditLogger auditLogger;

    @Override
    public Patient registerPatient(Patient patient, List<EmergencyContact> emergencyContacts) {
        log.info("Registering new patient with MRN: {}", patient.getMrn());
        
        // Validate MRN uniqueness
        if (patientRepository.existsByMrn(patient.getMrn())) {
            throw new IllegalArgumentException("Patient with MRN already exists: " + patient.getMrn());
        }

        // Validate at least one emergency contact
        if (emergencyContacts == null || emergencyContacts.isEmpty()) {
            throw new IllegalArgumentException("At least one emergency contact is required");
        }

        // Save patient first
        Patient savedPatient = patientRepository.save(patient);

        // Create medical record automatically
        MedicalRecord medicalRecord = new MedicalRecord(patient.getMrn(), savedPatient);
        medicalRecordRepository.save(medicalRecord);
        savedPatient.setMedicalRecord(medicalRecord);

        // Add emergency contacts
        for (EmergencyContact contact : emergencyContacts) {
            contact.setPatient(savedPatient);
            emergencyContactRepository.save(contact);
        }

        // Audit log
        auditLogger.logPatientRegistered(patient.getMrn());
        log.info("Patient registered successfully: MRN={}", patient.getMrn());
        
        return savedPatient;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Patient> getPatientByMrn(String mrn) {
        log.debug("Getting patient by MRN: {}", mrn);
        return patientRepository.findByMrn(mrn);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Patient> getPatientById(Long patientId) {
        log.debug("Getting patient by ID: {}", patientId);
        return patientRepository.findById(patientId);
    }

    @Override
    public Patient updatePatientDemographics(String mrn, Patient updatedPatient) {
        log.info("Updating patient demographics for MRN: {}", mrn);
        
        Patient existing = patientRepository.findByMrn(mrn)
                .orElseThrow(() -> new IllegalArgumentException("Patient not found with MRN: " + mrn));

        // Update demographic fields (MRN cannot be changed)
        existing.setFirstName(updatedPatient.getFirstName());
        existing.setLastName(updatedPatient.getLastName());
        existing.setDateOfBirth(updatedPatient.getDateOfBirth());
        existing.setGender(updatedPatient.getGender());
        existing.setBloodType(updatedPatient.getBloodType());
        existing.setPhone(updatedPatient.getPhone());
        existing.setAddress(updatedPatient.getAddress());

        Patient saved = patientRepository.save(existing);
        
        // Audit log (especially for sensitive changes)
        auditLogger.logPatientDemographicsUpdated(mrn);
        log.info("Patient demographics updated successfully for MRN: {}", mrn);
        
        return saved;
    }

    // Emergency Contact Methods
    
    @Override
    @Transactional(readOnly = true)
    public List<EmergencyContact> listEmergencyContacts(String mrn) {
        log.debug("Listing emergency contacts for MRN: {}", mrn);
        
        Patient patient = patientRepository.findByMrn(mrn)
                .orElseThrow(() -> new IllegalArgumentException("Patient not found with MRN: " + mrn));
        
        return patient.getEmergencyContacts();
    }

    @Override
    public EmergencyContact addEmergencyContact(String mrn, EmergencyContact emergencyContact) {
        log.info("Adding emergency contact for patient MRN: {}", mrn);
        
        Patient patient = patientRepository.findByMrn(mrn)
                .orElseThrow(() -> new IllegalArgumentException("Patient not found with MRN: " + mrn));

        // Validate contact data
        if (emergencyContact.getName() == null || emergencyContact.getName().trim().isEmpty()) {
            throw new IllegalArgumentException("Emergency contact name is required");
        }
        if (emergencyContact.getRelationship() == null || emergencyContact.getRelationship().trim().isEmpty()) {
            throw new IllegalArgumentException("Emergency contact relationship is required");
        }
        if (emergencyContact.getPhone() == null || emergencyContact.getPhone().trim().isEmpty()) {
            throw new IllegalArgumentException("Emergency contact phone is required");
        }

        emergencyContact.setPatient(patient);
        EmergencyContact saved = emergencyContactRepository.save(emergencyContact);
        
        // Audit log
        auditLogger.logEmergencyContactAdded(mrn, saved.getContactId());
        log.info("Emergency contact added successfully for MRN: {}", mrn);
        
        return saved;
    }

    @Override
    public EmergencyContact updateEmergencyContact(String mrn, Long contactId, EmergencyContact updatedContact) {
        log.info("Updating emergency contact: ID={}, MRN={}", contactId, mrn);
        
        // Validate patient exists
        Patient patient = patientRepository.findByMrn(mrn)
                .orElseThrow(() -> new IllegalArgumentException("Patient not found with MRN: " + mrn));

        // Get contact
        EmergencyContact existing = emergencyContactRepository.findById(contactId)
                .orElseThrow(() -> new IllegalArgumentException("Emergency contact not found with ID: " + contactId));

        // Validate contact belongs to patient
        if (!existing.getPatient().getPatientId().equals(patient.getPatientId())) {
            throw new IllegalArgumentException("Emergency contact does not belong to patient with MRN: " + mrn);
        }

        // Update fields
        existing.setName(updatedContact.getName());
        existing.setRelationship(updatedContact.getRelationship());
        existing.setPhone(updatedContact.getPhone());

        EmergencyContact saved = emergencyContactRepository.save(existing);
        
        log.info("Emergency contact updated successfully: ID={}", contactId);
        return saved;
    }

    @Override
    public void deleteEmergencyContact(String mrn, Long contactId) {
        log.info("Deleting emergency contact: ID={}, MRN={}", contactId, mrn);
        
        // Validate patient exists
        Patient patient = patientRepository.findByMrn(mrn)
                .orElseThrow(() -> new IllegalArgumentException("Patient not found with MRN: " + mrn));

        // Get contact
        EmergencyContact contact = emergencyContactRepository.findById(contactId)
                .orElseThrow(() -> new IllegalArgumentException("Emergency contact not found with ID: " + contactId));

        // Validate contact belongs to patient
        if (!contact.getPatient().getPatientId().equals(patient.getPatientId())) {
            throw new IllegalArgumentException("Emergency contact does not belong to patient with MRN: " + mrn);
        }

        // Check if it's the last emergency contact
        long contactCount = patient.getEmergencyContacts().size();
        if (contactCount <= 1) {
            throw new IllegalArgumentException("Cannot delete the last emergency contact. Patient must have at least one emergency contact.");
        }

        emergencyContactRepository.delete(contact);
        
        log.info("Emergency contact deleted successfully: ID={}", contactId);
    }

    // Insurance Policy Methods
    
    @Override
    @Transactional(readOnly = true)
    public List<InsurancePolicy> listInsurancePolicies(String mrn) {
        log.debug("Listing insurance policies for MRN: {}", mrn);
        
        Patient patient = patientRepository.findByMrn(mrn)
                .orElseThrow(() -> new IllegalArgumentException("Patient not found with MRN: " + mrn));
        
        return insurancePolicyRepository.findByPatient(patient);
    }

    @Override
    public InsurancePolicy addInsurancePolicy(String mrn, InsurancePolicy insurancePolicy) {
        log.info("Adding insurance policy for patient MRN: {}", mrn);
        
        Patient patient = patientRepository.findByMrn(mrn)
                .orElseThrow(() -> new IllegalArgumentException("Patient not found with MRN: " + mrn));

        // Validate policy data
        if (insurancePolicy.getPolicyNumber() == null || insurancePolicy.getPolicyNumber().trim().isEmpty()) {
            throw new IllegalArgumentException("Policy number is required");
        }

        insurancePolicy.setPatient(patient);

        // If marked as primary, set all other policies to non-primary
        if (insurancePolicy.isPrimary()) {
            List<InsurancePolicy> existingPolicies = insurancePolicyRepository.findByPatientAndIsPrimaryTrue(patient);
            for (InsurancePolicy policy : existingPolicies) {
                policy.setPrimary(false);
                insurancePolicyRepository.save(policy);
            }
        }

        InsurancePolicy saved = insurancePolicyRepository.save(insurancePolicy);
        
        // Audit log
        auditLogger.logInsurancePolicyAdded(mrn, saved.getId());
        log.info("Insurance policy added successfully for MRN: {}", mrn);
        
        return saved;
    }

    @Override
    public InsurancePolicy updateInsurancePolicy(String mrn, Long policyId, InsurancePolicy updatedPolicy) {
        log.info("Updating insurance policy: ID={}, MRN={}", policyId, mrn);
        
        // Validate patient exists
        Patient patient = patientRepository.findByMrn(mrn)
                .orElseThrow(() -> new IllegalArgumentException("Patient not found with MRN: " + mrn));

        // Get policy
        InsurancePolicy existing = insurancePolicyRepository.findById(policyId)
                .orElseThrow(() -> new IllegalArgumentException("Insurance policy not found with ID: " + policyId));

        // Validate policy belongs to patient
        if (!existing.getPatient().getPatientId().equals(patient.getPatientId())) {
            throw new IllegalArgumentException("Insurance policy does not belong to patient with MRN: " + mrn);
        }

        // If marked as primary, set all other policies to non-primary
        if (updatedPolicy.isPrimary() && !existing.isPrimary()) {
            List<InsurancePolicy> existingPolicies = insurancePolicyRepository.findByPatientAndIsPrimaryTrue(patient);
            for (InsurancePolicy policy : existingPolicies) {
                if (!policy.getId().equals(policyId)) {
                    policy.setPrimary(false);
                    insurancePolicyRepository.save(policy);
                }
            }
        }

        // Update fields
        existing.setProviderName(updatedPolicy.getProviderName());
        existing.setPolicyNumber(updatedPolicy.getPolicyNumber());
        existing.setGroupNumber(updatedPolicy.getGroupNumber());
        existing.setValidUntil(updatedPolicy.getValidUntil());
        existing.setPrimary(updatedPolicy.isPrimary());

        InsurancePolicy saved = insurancePolicyRepository.save(existing);
        
        // Audit log
        auditLogger.logInsurancePolicyUpdated(mrn, policyId);
        log.info("Insurance policy updated successfully: ID={}", policyId);
        
        return saved;
    }

    @Override
    public void deleteInsurancePolicy(String mrn, Long policyId) {
        log.info("Deleting insurance policy: ID={}, MRN={}", policyId, mrn);
        
        // Validate patient exists
        Patient patient = patientRepository.findByMrn(mrn)
                .orElseThrow(() -> new IllegalArgumentException("Patient not found with MRN: " + mrn));

        // Get policy
        InsurancePolicy policy = insurancePolicyRepository.findById(policyId)
                .orElseThrow(() -> new IllegalArgumentException("Insurance policy not found with ID: " + policyId));

        // Validate policy belongs to patient
        if (!policy.getPatient().getPatientId().equals(patient.getPatientId())) {
            throw new IllegalArgumentException("Insurance policy does not belong to patient with MRN: " + mrn);
        }

        insurancePolicyRepository.delete(policy);
        
        log.info("Insurance policy deleted successfully: ID={}", policyId);
    }
}
