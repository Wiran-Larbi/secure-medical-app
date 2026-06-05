package com.microservices.app.services.impl;

import com.microservices.app.logging.SecurityAuditLogger;
import com.microservices.app.models.LabOrder;
import com.microservices.app.models.LabResult;
import com.microservices.app.models.MedicalRecord;
import com.microservices.app.models.OrderPriority;
import com.microservices.app.models.Patient;
import com.microservices.app.models.RecordStatus;
import com.microservices.app.models.ResultStatus;
import com.microservices.app.repositories.LabOrderRepository;
import com.microservices.app.repositories.LabResultRepository;
import com.microservices.app.repositories.MedicalRecordRepository;
import com.microservices.app.repositories.PatientRepository;
import com.microservices.app.services.CareTeamService;
import com.microservices.app.services.LabOrderService;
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
public class LabOrderServiceImpl implements LabOrderService {

    private final LabOrderRepository labOrderRepository;
    private final LabResultRepository labResultRepository;
    private final PatientRepository patientRepository;
    private final MedicalRecordRepository medicalRecordRepository;
    private final CareTeamService careTeamService;
    private final SecurityAuditLogger auditLogger;

    @Override
    public LabOrder placeLabOrder(String mrn, LabOrder labOrder) {
        log.info("Placing lab order for patient MRN: {}", mrn);
        
        // Validate patient exists
        Patient patient = patientRepository.findByMrn(mrn)
                .orElseThrow(() -> new IllegalArgumentException("Patient not found with MRN: " + mrn));

        // Validate medical record exists and is not archived
        MedicalRecord medicalRecord = medicalRecordRepository.findByPatient(patient)
                .orElseThrow(() -> new IllegalArgumentException("Medical record not found for patient MRN: " + mrn));
        
        if (medicalRecord.isArchived()) {
            throw new IllegalStateException("Cannot place lab order for archived medical record");
        }

        // Validate clinical reason is required
        if (labOrder.getClinicalReason() == null || labOrder.getClinicalReason().trim().isEmpty()) {
            throw new IllegalArgumentException("Clinical reason is required for lab order");
        }

        // Validate clinician authorization (must be on active care team)
        if (labOrder.getClinician() != null) {
            careTeamService.validateClinicianAccess(mrn, labOrder.getClinician().getClinicianId());
        } else {
            throw new IllegalArgumentException("Clinician is required for lab order");
        }

        // Set patient and default values
        labOrder.setPatient(patient);
        if (labOrder.getPriority() == null) {
            labOrder.setPriority(OrderPriority.ROUTINE);
        }

        LabOrder saved = labOrderRepository.save(labOrder);
        
        // Touch medical record
        medicalRecord.setLastUpdatedAt(Instant.now());
        medicalRecordRepository.save(medicalRecord);
        
        // Audit log
        auditLogger.logLabOrderPlaced(mrn, saved.getId(), 
                labOrder.getClinician().getClinicianId(), labOrder.getTestName());
        log.info("Lab order placed successfully: ID={}, MRN={}, Test={}", 
                saved.getId(), mrn, labOrder.getTestName());
        
        return saved;
    }

    @Override
    @Transactional(readOnly = true)
    public List<LabOrder> listLabOrders(String mrn) {
        log.debug("Listing all lab orders for patient MRN: {}", mrn);
        
        Patient patient = patientRepository.findByMrn(mrn)
                .orElseThrow(() -> new IllegalArgumentException("Patient not found with MRN: " + mrn));
        
        return labOrderRepository.findByPatient(patient);
    }

    @Override
    @Transactional(readOnly = true)
    public List<LabOrder> listLabOrdersByPriority(String mrn, OrderPriority priority) {
        log.debug("Listing lab orders by priority {} for patient MRN: {}", priority, mrn);
        
        Patient patient = patientRepository.findByMrn(mrn)
                .orElseThrow(() -> new IllegalArgumentException("Patient not found with MRN: " + mrn));
        
        return labOrderRepository.findByPatientAndPriority(patient, priority);
    }

    @Override
    @Transactional(readOnly = true)
    public List<LabOrder> listPendingLabOrders(String mrn) {
        log.debug("Listing pending lab orders for patient MRN: {}", mrn);
        
        Patient patient = patientRepository.findByMrn(mrn)
                .orElseThrow(() -> new IllegalArgumentException("Patient not found with MRN: " + mrn));
        
        return labOrderRepository.findPendingByPatient(patient);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<LabOrder> getLabOrderById(String mrn, Long labOrderId) {
        log.debug("Getting lab order by ID: {}, MRN: {}", labOrderId, mrn);
        
        // Validate lab order belongs to patient
        validateLabOrderBelongsToPatient(mrn, labOrderId);
        
        return labOrderRepository.findById(labOrderId);
    }

    @Override
    public LabResult recordLabResult(String mrn, Long labOrderId, LabResult labResult) {
        log.info("Recording lab result for lab order: ID={}, MRN={}", labOrderId, mrn);
        
        // Validate patient exists
        Patient patient = patientRepository.findByMrn(mrn)
                .orElseThrow(() -> new IllegalArgumentException("Patient not found with MRN: " + mrn));

        // Validate medical record is not archived
        MedicalRecord medicalRecord = medicalRecordRepository.findByPatient(patient)
                .orElseThrow(() -> new IllegalArgumentException("Medical record not found for patient MRN: " + mrn));
        
        if (medicalRecord.isArchived()) {
            throw new IllegalStateException("Cannot record lab result for archived medical record");
        }

        // Get lab order
        LabOrder labOrder = labOrderRepository.findById(labOrderId)
                .orElseThrow(() -> new IllegalArgumentException("Lab order not found with ID: " + labOrderId));

        // Validate lab order belongs to patient
        validateLabOrderBelongsToPatient(mrn, labOrderId);

        // Lab order must not already have a result
        if (labResultRepository.existsByLabOrder(labOrder)) {
            throw new IllegalArgumentException("Lab order already has a result. Use correctLabResult to modify.");
        }

        // Set lab order and default values
        labResult.setLabOrder(labOrder);
        if (labResult.getStatus() == null) {
            labResult.setStatus(ResultStatus.PRELIMINARY);
        }
        if (labResult.getResultDate() == null) {
            labResult.setResultDate(Instant.now());
        }

        LabResult saved = labResultRepository.save(labResult);
        
        // Touch medical record
        medicalRecord.setLastUpdatedAt(Instant.now());
        medicalRecordRepository.save(medicalRecord);
        
        // Audit log
        auditLogger.logLabResultRecorded(mrn, labOrderId, saved.getId());
        log.info("Lab result recorded successfully: ID={}, LabOrderID={}", saved.getId(), labOrderId);
        
        return saved;
    }

    @Override
    public LabResult correctLabResult(String mrn, Long labOrderId, LabResult correctedResult, String correctionReason) {
        log.info("Correcting lab result for lab order: ID={}, MRN={}", labOrderId, mrn);
        
        // Validate patient exists
        Patient patient = patientRepository.findByMrn(mrn)
                .orElseThrow(() -> new IllegalArgumentException("Patient not found with MRN: " + mrn));

        // Validate correction reason is required
        if (correctionReason == null || correctionReason.trim().isEmpty()) {
            throw new IllegalArgumentException("Correction reason is required");
        }

        // Get lab order
        LabOrder labOrder = labOrderRepository.findById(labOrderId)
                .orElseThrow(() -> new IllegalArgumentException("Lab order not found with ID: " + labOrderId));

        // Validate lab order belongs to patient
        validateLabOrderBelongsToPatient(mrn, labOrderId);

        // Get existing result
        LabResult existingResult = labResultRepository.findByLabOrder(labOrder)
                .orElseThrow(() -> new IllegalArgumentException("Lab result not found for lab order ID: " + labOrderId));

        // Create correction (preserves original result history)
        // Update existing result with corrected values
        if (correctedResult.getResultValue() != null) {
            existingResult.setResultValue(correctedResult.getResultValue());
        }
        if (correctedResult.getUnit() != null) {
            existingResult.setUnit(correctedResult.getUnit());
        }
        if (correctedResult.getReferenceRange() != null) {
            existingResult.setReferenceRange(correctedResult.getReferenceRange());
        }
        if (correctedResult.getReportAttachmentUrl() != null) {
            existingResult.setReportAttachmentUrl(correctedResult.getReportAttachmentUrl());
        }
        
        // Mark as corrected
        existingResult.setStatus(ResultStatus.CORRECTED);
        existingResult.setCorrectionReason(correctionReason);
        existingResult.setResultDate(Instant.now()); // Update result date to correction time

        LabResult saved = labResultRepository.save(existingResult);
        
        // Touch medical record
        MedicalRecord medicalRecord = medicalRecordRepository.findByPatient(patient)
                .orElseThrow(() -> new IllegalArgumentException("Medical record not found for patient MRN: " + mrn));
        medicalRecord.setLastUpdatedAt(Instant.now());
        medicalRecordRepository.save(medicalRecord);
        
        // Audit log
        auditLogger.logLabResultCorrected(mrn, labOrderId, saved.getId(), correctionReason);
        log.info("Lab result corrected successfully: ID={}, LabOrderID={}", saved.getId(), labOrderId);
        
        return saved;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<LabResult> getLabResult(Long labOrderId) {
        log.debug("Getting lab result for lab order: ID={}", labOrderId);
        
        LabOrder labOrder = labOrderRepository.findById(labOrderId)
                .orElseThrow(() -> new IllegalArgumentException("Lab order not found with ID: " + labOrderId));
        
        return labResultRepository.findByLabOrder(labOrder);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean hasResult(Long labOrderId) {
        log.debug("Checking if lab order has result: ID={}", labOrderId);
        
        LabOrder labOrder = labOrderRepository.findById(labOrderId)
                .orElseThrow(() -> new IllegalArgumentException("Lab order not found with ID: " + labOrderId));
        
        return labResultRepository.existsByLabOrder(labOrder);
    }

    @Override
    @Transactional(readOnly = true)
    public void validateLabOrderBelongsToPatient(String mrn, Long labOrderId) {
        log.debug("Validating lab order belongs to patient: LabOrderID={}, MRN={}", labOrderId, mrn);
        
        Patient patient = patientRepository.findByMrn(mrn)
                .orElseThrow(() -> new IllegalArgumentException("Patient not found with MRN: " + mrn));
        
        LabOrder labOrder = labOrderRepository.findById(labOrderId)
                .orElseThrow(() -> new IllegalArgumentException("Lab order not found with ID: " + labOrderId));
        
        if (!labOrder.getPatient().getPatientId().equals(patient.getPatientId())) {
            throw new IllegalArgumentException("Lab order does not belong to patient with MRN: " + mrn);
        }
    }
}
