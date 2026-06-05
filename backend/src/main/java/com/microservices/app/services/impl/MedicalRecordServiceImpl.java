package com.microservices.app.services.impl;

import com.microservices.app.logging.SecurityAuditLogger;
import com.microservices.app.models.EmergencyAccess;
import com.microservices.app.models.MedicalRecord;
import com.microservices.app.models.Patient;
import com.microservices.app.models.RecordStatus;
import com.microservices.app.repositories.EmergencyAccessRepository;
import com.microservices.app.repositories.MedicalRecordRepository;
import com.microservices.app.repositories.PatientRepository;
import com.microservices.app.services.MedicalRecordService;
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
public class MedicalRecordServiceImpl implements MedicalRecordService {

    private final MedicalRecordRepository medicalRecordRepository;
    private final PatientRepository patientRepository;
    private final EmergencyAccessRepository emergencyAccessRepository;
    private final SecurityAuditLogger auditLogger;

    @Override
    @Transactional(readOnly = true)
    public Optional<MedicalRecord> getMedicalRecordByMrn(String mrn) {
        log.debug("Getting medical record by MRN: {}", mrn);
        return medicalRecordRepository.findByMrn(mrn);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<MedicalRecord> getMedicalRecordByPatientId(Long patientId) {
        log.debug("Getting medical record by patient ID: {}", patientId);
        Patient patient = patientRepository.findById(patientId)
                .orElseThrow(() -> new IllegalArgumentException("Patient not found with ID: " + patientId));
        return Optional.ofNullable(patient.getMedicalRecord());
    }

    @Override
    public MedicalRecord updateRecordStatus(String mrn, RecordStatus newStatus, String reason) {
        log.info("Updating medical record status for MRN: {} to {}", mrn, newStatus);
        
        MedicalRecord record = medicalRecordRepository.findByMrn(mrn)
                .orElseThrow(() -> new IllegalArgumentException("Medical record not found for MRN: " + mrn));

        // Validate status transition
        validateStatusTransition(record.getStatus(), newStatus);

        record.setStatus(newStatus);
        record.setLastUpdatedAt(Instant.now());
        
        MedicalRecord savedRecord = medicalRecordRepository.save(record);
        
        // Audit log
        auditLogger.logMedicalRecordStatusChange(mrn, newStatus.name(), reason);
        log.info("Medical record status updated successfully for MRN: {}", mrn);
        
        return savedRecord;
    }

    @Override
    public MedicalRecord archiveRecord(String mrn, String reason) {
        log.info("Archiving medical record for MRN: {}", mrn);
        
        MedicalRecord record = medicalRecordRepository.findByMrn(mrn)
                .orElseThrow(() -> new IllegalArgumentException("Medical record not found for MRN: " + mrn));

        if (record.isArchived()) {
            throw new IllegalStateException("Medical record is already archived");
        }

        record.setArchived(true);
        record.setLastUpdatedAt(Instant.now());
        
        MedicalRecord savedRecord = medicalRecordRepository.save(record);
        
        // Audit log
        auditLogger.logMedicalRecordArchived(mrn, reason);
        log.info("Medical record archived successfully for MRN: {}", mrn);
        
        return savedRecord;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isRecordArchived(String mrn) {
        MedicalRecord record = medicalRecordRepository.findByMrn(mrn)
                .orElseThrow(() -> new IllegalArgumentException("Medical record not found for MRN: " + mrn));
        return record.isArchived();
    }

    @Override
    public void validateRecordNotArchived(String mrn) {
        if (isRecordArchived(mrn)) {
            throw new IllegalStateException("Cannot modify archived medical record");
        }
    }

    @Override
    public EmergencyAccess recordEmergencyAccess(String mrn, String reason, String accessedBy) {
        log.warn("Recording emergency access for MRN: {} by {}", mrn, accessedBy);
        
        // Validate patient exists
        patientRepository.findByMrn(mrn)
                .orElseThrow(() -> new IllegalArgumentException("Patient not found with MRN: " + mrn));

        if (reason == null || reason.trim().isEmpty()) {
            throw new IllegalArgumentException("Emergency access reason is required");
        }

        EmergencyAccess emergencyAccess = new EmergencyAccess(mrn, reason, accessedBy);
        EmergencyAccess saved = emergencyAccessRepository.save(emergencyAccess);
        
        // Strong audit logging for emergency access
        auditLogger.logEmergencyAccess(mrn, reason, accessedBy);
        log.warn("Emergency access recorded: ID={}, MRN={}, AccessedBy={}", 
                saved.getId(), mrn, accessedBy);
        
        return saved;
    }

    @Override
    @Transactional(readOnly = true)
    public List<EmergencyAccess> listEmergencyAccessLogs(String mrn) {
        log.debug("Listing emergency access logs for MRN: {}", mrn);
        
        // Validate patient exists
        patientRepository.findByMrn(mrn)
                .orElseThrow(() -> new IllegalArgumentException("Patient not found with MRN: " + mrn));
        
        return emergencyAccessRepository.findByMrn(mrn);
    }

    @Override
    @Transactional(readOnly = true)
    public List<EmergencyAccess> getAllEmergencyAccessLogs() {
        log.debug("Retrieving all emergency access logs (admin function)");
        return emergencyAccessRepository.findAll();
    }

    @Override
    public void touchMedicalRecord(String mrn) {
        log.debug("Updating lastUpdatedAt for medical record: {}", mrn);
        
        MedicalRecord record = medicalRecordRepository.findByMrn(mrn)
                .orElseThrow(() -> new IllegalArgumentException("Medical record not found for MRN: " + mrn));
        
        record.setLastUpdatedAt(Instant.now());
        medicalRecordRepository.save(record);
    }

    /**
     * Validates that a status transition is valid.
     * Add business rules for valid transitions here.
     */
    private void validateStatusTransition(RecordStatus currentStatus, RecordStatus newStatus) {
        // Example validation: Cannot transition from DECEASED to any other status
        if (currentStatus == RecordStatus.DECEASED && newStatus != RecordStatus.DECEASED) {
            throw new IllegalArgumentException("Cannot change status from DECEASED");
        }
        
        // Add more transition rules as needed
        log.debug("Status transition validated: {} -> {}", currentStatus, newStatus);
    }
}
