package com.microservices.app.services.impl;

import com.microservices.app.logging.SecurityAuditLogger;
import com.microservices.app.models.Diagnosis;
import com.microservices.app.models.MedicalRecord;
import com.microservices.app.models.Patient;
import com.microservices.app.models.RecordStatus;
import com.microservices.app.repositories.DiagnosisRepository;
import com.microservices.app.repositories.MedicalRecordRepository;
import com.microservices.app.repositories.PatientRepository;
import com.microservices.app.services.CareTeamService;
import com.microservices.app.services.DiagnosisService;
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
public class DiagnosisServiceImpl implements DiagnosisService {

    private final DiagnosisRepository diagnosisRepository;
    private final PatientRepository patientRepository;
    private final MedicalRecordRepository medicalRecordRepository;
    private final CareTeamService careTeamService;
    private final SecurityAuditLogger auditLogger;

    @Override
    public Diagnosis addDiagnosis(String mrn, Diagnosis diagnosis) {
        log.info("Adding diagnosis for patient MRN: {}", mrn);
        
        // Validate patient exists
        Patient patient = patientRepository.findByMrn(mrn)
                .orElseThrow(() -> new IllegalArgumentException("Patient not found with MRN: " + mrn));

        // Validate medical record exists and is not archived
        MedicalRecord medicalRecord = medicalRecordRepository.findByPatient(patient)
                .orElseThrow(() -> new IllegalArgumentException("Medical record not found for patient MRN: " + mrn));
        
        if (medicalRecord.isArchived()) {
            throw new IllegalStateException("Cannot add diagnosis to archived medical record");
        }

        // Validate clinician authorization (must be on active care team)
        if (diagnosis.getClinician() != null) {
            careTeamService.validateClinicianAccess(mrn, diagnosis.getClinician().getClinicianId());
        } else {
            throw new IllegalArgumentException("Clinician is required for diagnosis");
        }

        // Set patient and default values
        diagnosis.setPatient(patient);
        diagnosis.setActive(true);
        // diagnosedOn should be set by the caller, not here

        Diagnosis saved = diagnosisRepository.save(diagnosis);
        
        // Touch medical record (update lastUpdatedAt)
        medicalRecord.setLastUpdatedAt(Instant.now());
        medicalRecordRepository.save(medicalRecord);
        
        // Audit log
        auditLogger.logDiagnosisAdded(mrn, saved.getId(), 
                diagnosis.getClinician().getClinicianId());
        log.info("Diagnosis added successfully: ID={}, MRN={}", saved.getId(), mrn);
        
        return saved;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Diagnosis> listDiagnoses(String mrn) {
        log.debug("Listing all diagnoses for patient MRN: {}", mrn);
        
        Patient patient = patientRepository.findByMrn(mrn)
                .orElseThrow(() -> new IllegalArgumentException("Patient not found with MRN: " + mrn));
        
        return diagnosisRepository.findByPatient(patient);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Diagnosis> listActiveDiagnoses(String mrn) {
        log.debug("Listing active diagnoses for patient MRN: {}", mrn);
        
        Patient patient = patientRepository.findByMrn(mrn)
                .orElseThrow(() -> new IllegalArgumentException("Patient not found with MRN: " + mrn));
        
        return diagnosisRepository.findByPatientAndActive(patient, true);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Diagnosis> getDiagnosisById(Long diagnosisId) {
        log.debug("Getting diagnosis by ID: {}", diagnosisId);
        return diagnosisRepository.findById(diagnosisId);
    }

    @Override
    public Diagnosis updateDiagnosis(String mrn, Long diagnosisId, Diagnosis updatedDiagnosis) {
        log.info("Updating diagnosis: ID={}, MRN={}", diagnosisId, mrn);
        
        // Validate patient exists
        Patient patient = patientRepository.findByMrn(mrn)
                .orElseThrow(() -> new IllegalArgumentException("Patient not found with MRN: " + mrn));

        // Validate medical record is not archived
        MedicalRecord medicalRecord = medicalRecordRepository.findByPatient(patient)
                .orElseThrow(() -> new IllegalArgumentException("Medical record not found for patient MRN: " + mrn));
        
        if (medicalRecord.isArchived()) {
            throw new IllegalStateException("Cannot update diagnosis in archived medical record");
        }

        // Get existing diagnosis
        Diagnosis diagnosis = diagnosisRepository.findById(diagnosisId)
                .orElseThrow(() -> new IllegalArgumentException("Diagnosis not found with ID: " + diagnosisId));

        // Validate diagnosis belongs to patient
        validateDiagnosisBelongsToPatient(mrn, diagnosisId);

        // Update fields
        if (updatedDiagnosis.getIcdCode() != null) {
            diagnosis.setIcdCode(updatedDiagnosis.getIcdCode());
        }
        if (updatedDiagnosis.getDescription() != null) {
            diagnosis.setDescription(updatedDiagnosis.getDescription());
        }
        if (updatedDiagnosis.getType() != null) {
            diagnosis.setType(updatedDiagnosis.getType());
        }
        if (updatedDiagnosis.getResolutionReason() != null) {
            diagnosis.setResolutionReason(updatedDiagnosis.getResolutionReason());
        }
        // Allow updating active status
        diagnosis.setActive(updatedDiagnosis.isActive());

        Diagnosis saved = diagnosisRepository.save(diagnosis);
        
        // Touch medical record
        medicalRecord.setLastUpdatedAt(Instant.now());
        medicalRecordRepository.save(medicalRecord);
        
        // Audit log
        auditLogger.logDiagnosisUpdated(mrn, diagnosisId);
        log.info("Diagnosis updated successfully: ID={}", diagnosisId);
        
        return saved;
    }

    @Override
    public Diagnosis markDiagnosisInactive(String mrn, Long diagnosisId, String resolutionReason) {
        log.info("Marking diagnosis inactive: ID={}, MRN={}", diagnosisId, mrn);
        
        // Validate patient exists
        Patient patient = patientRepository.findByMrn(mrn)
                .orElseThrow(() -> new IllegalArgumentException("Patient not found with MRN: " + mrn));

        // Validate medical record is not archived
        MedicalRecord medicalRecord = medicalRecordRepository.findByPatient(patient)
                .orElseThrow(() -> new IllegalArgumentException("Medical record not found for patient MRN: " + mrn));
        
        if (medicalRecord.isArchived()) {
            throw new IllegalStateException("Cannot modify diagnosis in archived medical record");
        }

        // Get existing diagnosis
        Diagnosis diagnosis = diagnosisRepository.findById(diagnosisId)
                .orElseThrow(() -> new IllegalArgumentException("Diagnosis not found with ID: " + diagnosisId));

        // Validate diagnosis belongs to patient
        validateDiagnosisBelongsToPatient(mrn, diagnosisId);

        // Mark as inactive (preserved for clinical history)
        diagnosis.setActive(false);
        diagnosis.setResolutionReason(resolutionReason);

        Diagnosis saved = diagnosisRepository.save(diagnosis);
        
        // Touch medical record
        medicalRecord.setLastUpdatedAt(Instant.now());
        medicalRecordRepository.save(medicalRecord);
        
        // Audit log
        auditLogger.logDiagnosisInactivated(mrn, diagnosisId, resolutionReason);
        log.info("Diagnosis marked inactive: ID={}", diagnosisId);
        
        return saved;
    }

    @Override
    public void deleteDiagnosis(String mrn, Long diagnosisId) {
        log.info("Deleting (soft delete) diagnosis: ID={}, MRN={}", diagnosisId, mrn);
        
        // Soft delete - just mark as inactive
        markDiagnosisInactive(mrn, diagnosisId, "Deleted by user");
    }

    @Override
    @Transactional(readOnly = true)
    public void validateDiagnosisBelongsToPatient(String mrn, Long diagnosisId) {
        log.debug("Validating diagnosis belongs to patient: DiagnosisID={}, MRN={}", diagnosisId, mrn);
        
        Patient patient = patientRepository.findByMrn(mrn)
                .orElseThrow(() -> new IllegalArgumentException("Patient not found with MRN: " + mrn));
        
        Diagnosis diagnosis = diagnosisRepository.findById(diagnosisId)
                .orElseThrow(() -> new IllegalArgumentException("Diagnosis not found with ID: " + diagnosisId));
        
        if (!diagnosis.getPatient().getPatientId().equals(patient.getPatientId())) {
            throw new IllegalArgumentException("Diagnosis does not belong to patient with MRN: " + mrn);
        }
    }
}
