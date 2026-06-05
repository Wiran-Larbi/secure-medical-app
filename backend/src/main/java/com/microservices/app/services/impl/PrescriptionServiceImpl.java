package com.microservices.app.services.impl;

import com.microservices.app.logging.SecurityAuditLogger;
import com.microservices.app.models.Clinician;
import com.microservices.app.models.ClinicianType;
import com.microservices.app.models.MedicalRecord;
import com.microservices.app.models.Patient;
import com.microservices.app.models.Prescription;
import com.microservices.app.models.PrescriptionStatus;
import com.microservices.app.models.RecordStatus;
import com.microservices.app.repositories.ClinicianRepository;
import com.microservices.app.repositories.MedicalRecordRepository;
import com.microservices.app.repositories.PatientRepository;
import com.microservices.app.repositories.PrescriptionRepository;
import com.microservices.app.services.CareTeamService;
import com.microservices.app.services.PrescriptionService;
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
public class PrescriptionServiceImpl implements PrescriptionService {

    private final PrescriptionRepository prescriptionRepository;
    private final PatientRepository patientRepository;
    private final ClinicianRepository clinicianRepository;
    private final MedicalRecordRepository medicalRecordRepository;
    private final CareTeamService careTeamService;
    private final SecurityAuditLogger auditLogger;

    @Override
    public Prescription issuePrescription(String mrn, Prescription prescription) {
        log.info("Issuing prescription for patient MRN: {}", mrn);
        
        // Validate patient exists
        Patient patient = patientRepository.findByMrn(mrn)
                .orElseThrow(() -> new IllegalArgumentException("Patient not found with MRN: " + mrn));

        // Validate medical record exists and is not archived
        MedicalRecord medicalRecord = medicalRecordRepository.findByPatient(patient)
                .orElseThrow(() -> new IllegalArgumentException("Medical record not found for patient MRN: " + mrn));
        
        if (medicalRecord.isArchived()) {
            throw new IllegalStateException("Cannot issue prescription for archived medical record");
        }

        if (prescription.getClinician() == null) {
            throw new IllegalArgumentException("Clinician is required for prescription");
        }
        Clinician clinician = clinicianRepository.findById(prescription.getClinician().getClinicianId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Clinician not found with ID: " + prescription.getClinician().getClinicianId()));

        // Validate clinician authorization (must be on active care team)
        careTeamService.validateClinicianAccess(mrn, clinician.getClinicianId());
        validatePrescriber(clinician);

        // Set patient and default values
        prescription.setPatient(patient);
        prescription.setClinician(clinician);
        if (prescription.getStatus() == null) {
            prescription.setStatus(PrescriptionStatus.ACTIVE);
        }

        Prescription saved = prescriptionRepository.save(prescription);
        
        // Touch medical record
        medicalRecord.setLastUpdatedAt(Instant.now());
        medicalRecordRepository.save(medicalRecord);
        
        // Audit log
        auditLogger.logPrescriptionIssued(mrn, saved.getId(), 
                prescription.getClinician().getClinicianId(), prescription.getMedicationName());
        log.info("Prescription issued successfully: ID={}, MRN={}, Medication={}", 
                saved.getId(), mrn, prescription.getMedicationName());
        
        return saved;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Prescription> listPrescriptions(String mrn) {
        log.debug("Listing all prescriptions for patient MRN: {}", mrn);
        
        Patient patient = patientRepository.findByMrn(mrn)
                .orElseThrow(() -> new IllegalArgumentException("Patient not found with MRN: " + mrn));
        
        return prescriptionRepository.findByPatient(patient);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Prescription> listPrescriptionsByStatus(String mrn, PrescriptionStatus status) {
        log.debug("Listing prescriptions by status {} for patient MRN: {}", status, mrn);
        
        Patient patient = patientRepository.findByMrn(mrn)
                .orElseThrow(() -> new IllegalArgumentException("Patient not found with MRN: " + mrn));
        
        return prescriptionRepository.findByPatientAndStatus(patient, status);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Prescription> getPrescriptionById(String mrn, Long prescriptionId) {
        log.debug("Getting prescription by ID: {}, MRN: {}", prescriptionId, mrn);
        
        // Validate prescription belongs to patient
        validatePrescriptionBelongsToPatient(mrn, prescriptionId);
        
        return prescriptionRepository.findById(prescriptionId);
    }

    @Override
    public Prescription updatePrescriptionStatus(String mrn, Long prescriptionId, 
                                                PrescriptionStatus newStatus, String statusReason) {
        log.info("Updating prescription status: ID={}, MRN={}, NewStatus={}", prescriptionId, mrn, newStatus);
        
        // Validate patient exists
        Patient patient = patientRepository.findByMrn(mrn)
                .orElseThrow(() -> new IllegalArgumentException("Patient not found with MRN: " + mrn));

        // Get existing prescription
        Prescription prescription = prescriptionRepository.findById(prescriptionId)
                .orElseThrow(() -> new IllegalArgumentException("Prescription not found with ID: " + prescriptionId));

        // Validate prescription belongs to patient
        validatePrescriptionBelongsToPatient(mrn, prescriptionId);

        // Validate status transition
        validateStatusTransition(prescription.getStatus(), newStatus);

        // Update status (prescription is never deleted; status changes preserve history)
        prescription.setStatus(newStatus);
        prescription.setStatusReason(statusReason);

        Prescription saved = prescriptionRepository.save(prescription);
        
        // Audit log
        auditLogger.logPrescriptionStatusUpdated(mrn, prescriptionId, newStatus.name(), statusReason);
        log.info("Prescription status updated successfully: ID={}, NewStatus={}", prescriptionId, newStatus);
        
        return saved;
    }

    @Override
    public Prescription renewPrescription(String mrn, Long originalPrescriptionId, Prescription renewedPrescription) {
        log.info("Renewing prescription: OriginalID={}, MRN={}", originalPrescriptionId, mrn);
        
        // Validate patient exists
        Patient patient = patientRepository.findByMrn(mrn)
                .orElseThrow(() -> new IllegalArgumentException("Patient not found with MRN: " + mrn));

        // Validate medical record is not archived
        MedicalRecord medicalRecord = medicalRecordRepository.findByPatient(patient)
                .orElseThrow(() -> new IllegalArgumentException("Medical record not found for patient MRN: " + mrn));
        
        if (medicalRecord.isArchived()) {
            throw new IllegalStateException("Cannot renew prescription for archived medical record");
        }

        // Get original prescription
        Prescription originalPrescription = prescriptionRepository.findById(originalPrescriptionId)
                .orElseThrow(() -> new IllegalArgumentException("Original prescription not found with ID: " + originalPrescriptionId));

        // Validate original prescription belongs to patient
        validatePrescriptionBelongsToPatient(mrn, originalPrescriptionId);

        if (renewedPrescription.getClinician() == null) {
            throw new IllegalArgumentException("Clinician is required for prescription renewal");
        }
        Clinician clinician = clinicianRepository.findById(renewedPrescription.getClinician().getClinicianId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Clinician not found with ID: " + renewedPrescription.getClinician().getClinicianId()));

        // Validate clinician authorization
        careTeamService.validateClinicianAccess(mrn, clinician.getClinicianId());
        validatePrescriber(clinician);

        // Create new prescription linked to original
        renewedPrescription.setPatient(patient);
        renewedPrescription.setClinician(clinician);
        renewedPrescription.setMedicationName(originalPrescription.getMedicationName());
        renewedPrescription.setDosage(originalPrescription.getDosage());
        renewedPrescription.setFrequency(originalPrescription.getFrequency());
        renewedPrescription.setRenewedFromPrescription(originalPrescription);
        renewedPrescription.setStatus(PrescriptionStatus.ACTIVE);

        Prescription saved = prescriptionRepository.save(renewedPrescription);
        
        // Touch medical record
        medicalRecord.setLastUpdatedAt(Instant.now());
        medicalRecordRepository.save(medicalRecord);
        
        // Audit log
        auditLogger.logPrescriptionRenewed(mrn, originalPrescriptionId, saved.getId(), 
                clinician.getClinicianId());
        log.info("Prescription renewed successfully: NewID={}, OriginalID={}", saved.getId(), originalPrescriptionId);
        
        return saved;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Prescription> getRenewalChain(Long prescriptionId) {
        log.debug("Getting renewal chain for prescription: ID={}", prescriptionId);
        
        Prescription originalPrescription = prescriptionRepository.findById(prescriptionId)
                .orElseThrow(() -> new IllegalArgumentException("Prescription not found with ID: " + prescriptionId));
        
        return prescriptionRepository.findByRenewedFromPrescription(originalPrescription);
    }

    @Override
    @Transactional(readOnly = true)
    public void validatePrescriptionBelongsToPatient(String mrn, Long prescriptionId) {
        log.debug("Validating prescription belongs to patient: PrescriptionID={}, MRN={}", prescriptionId, mrn);
        
        Patient patient = patientRepository.findByMrn(mrn)
                .orElseThrow(() -> new IllegalArgumentException("Patient not found with MRN: " + mrn));
        
        Prescription prescription = prescriptionRepository.findById(prescriptionId)
                .orElseThrow(() -> new IllegalArgumentException("Prescription not found with ID: " + prescriptionId));
        
        if (!prescription.getPatient().getPatientId().equals(patient.getPatientId())) {
            throw new IllegalArgumentException("Prescription does not belong to patient with MRN: " + mrn);
        }
    }

    /**
     * Validate prescription status transitions.
     * Valid transitions:
     * - ACTIVE -> COMPLETED, CANCELLED, ON_HOLD
     * - ON_HOLD -> ACTIVE, CANCELLED
     * - COMPLETED -> (no transitions)
     * - CANCELLED -> (no transitions)
     */
    private void validateStatusTransition(PrescriptionStatus currentStatus, PrescriptionStatus newStatus) {
        if (currentStatus == newStatus) {
            return; // Same status is allowed
        }

        switch (currentStatus) {
            case ACTIVE:
                if (newStatus != PrescriptionStatus.COMPLETED && 
                    newStatus != PrescriptionStatus.CANCELLED && 
                    newStatus != PrescriptionStatus.ON_HOLD) {
                    throw new IllegalArgumentException(
                            "Invalid status transition from ACTIVE to " + newStatus);
                }
                break;
            case ON_HOLD:
                if (newStatus != PrescriptionStatus.ACTIVE && 
                    newStatus != PrescriptionStatus.CANCELLED) {
                    throw new IllegalArgumentException(
                            "Invalid status transition from ON_HOLD to " + newStatus);
                }
                break;
            case COMPLETED:
            case CANCELLED:
                throw new IllegalArgumentException(
                        "Cannot change status from " + currentStatus + ". Status is final.");
            default:
                throw new IllegalArgumentException("Unknown prescription status: " + currentStatus);
        }
    }

    private void validatePrescriber(Clinician clinician) {
        if (clinician.getType() == ClinicianType.NURSE || clinician.getType() == ClinicianType.RADIOLOGIST) {
            throw new SecurityException("Clinician type is not allowed to prescribe: " + clinician.getType());
        }
    }
}
