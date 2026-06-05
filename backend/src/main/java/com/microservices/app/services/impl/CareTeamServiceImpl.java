package com.microservices.app.services.impl;

import com.microservices.app.logging.SecurityAuditLogger;
import com.microservices.app.models.CareTeamAssignment;
import com.microservices.app.models.CareTeamStatus;
import com.microservices.app.models.Clinician;
import com.microservices.app.models.Patient;
import com.microservices.app.repositories.CareTeamAssignmentRepository;
import com.microservices.app.repositories.ClinicianRepository;
import com.microservices.app.repositories.PatientRepository;
import com.microservices.app.services.CareTeamService;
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
public class CareTeamServiceImpl implements CareTeamService {

    private final CareTeamAssignmentRepository careTeamAssignmentRepository;
    private final PatientRepository patientRepository;
    private final ClinicianRepository clinicianRepository;
    private final SecurityAuditLogger auditLogger;

    @Override
    public CareTeamAssignment assignClinicianToPatient(String mrn, Long clinicianId, String role, String reason) {
        log.info("Assigning clinician {} to patient MRN: {} with role: {}", clinicianId, mrn, role);
        
        // Validate patient exists
        Patient patient = patientRepository.findByMrn(mrn)
                .orElseThrow(() -> new IllegalArgumentException("Patient not found with MRN: " + mrn));

        // Validate clinician exists
        Clinician clinician = clinicianRepository.findById(clinicianId)
                .orElseThrow(() -> new IllegalArgumentException("Clinician not found with ID: " + clinicianId));

        // Check for duplicate active assignment with same role
        boolean duplicateExists = careTeamAssignmentRepository.existsByPatientAndClinicianAndStatus(
                patient, clinician, CareTeamStatus.ACTIVE);
        
        if (duplicateExists) {
            // Check if it's the same role
            List<CareTeamAssignment> existingAssignments = careTeamAssignmentRepository.findByPatient(patient);
            boolean sameRoleExists = existingAssignments.stream()
                    .anyMatch(a -> a.getClinician().getClinicianId().equals(clinicianId) 
                            && a.getStatus() == CareTeamStatus.ACTIVE 
                            && a.getRole().equalsIgnoreCase(role));
            
            if (sameRoleExists) {
                throw new IllegalArgumentException(
                        "Clinician is already assigned to this patient with the same role");
            }
        }

        // Create assignment
        CareTeamAssignment assignment = new CareTeamAssignment();
        assignment.setPatient(patient);
        assignment.setClinician(clinician);
        assignment.setRole(role);
        assignment.setReason(reason);
        assignment.setStatus(CareTeamStatus.ACTIVE);
        assignment.setAssignedAt(Instant.now());

        CareTeamAssignment saved = careTeamAssignmentRepository.save(assignment);
        
        // Audit log
        auditLogger.logCareTeamAssignment(mrn, clinicianId, role);
        log.info("Care team assignment created successfully: ID={}, MRN={}, ClinicianID={}", 
                saved.getAssignmentId(), mrn, clinicianId);
        
        return saved;
    }

    @Override
    @Transactional(readOnly = true)
    public List<CareTeamAssignment> listPatientCareTeam(String mrn) {
        log.debug("Listing care team for patient MRN: {}", mrn);
        
        Patient patient = patientRepository.findByMrn(mrn)
                .orElseThrow(() -> new IllegalArgumentException("Patient not found with MRN: " + mrn));
        
        return careTeamAssignmentRepository.findByPatient(patient);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CareTeamAssignment> listActiveCareTeam(String mrn) {
        log.debug("Listing active care team for patient MRN: {}", mrn);
        
        Patient patient = patientRepository.findByMrn(mrn)
                .orElseThrow(() -> new IllegalArgumentException("Patient not found with MRN: " + mrn));
        
        return careTeamAssignmentRepository.findByPatient(patient).stream()
                .filter(a -> a.getStatus() == CareTeamStatus.ACTIVE)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<CareTeamAssignment> listClinicianPatients(Long clinicianId) {
        log.debug("Listing patients for clinician ID: {}", clinicianId);
        
        Clinician clinician = clinicianRepository.findById(clinicianId)
                .orElseThrow(() -> new IllegalArgumentException("Clinician not found with ID: " + clinicianId));
        
        return careTeamAssignmentRepository.findByClinician(clinician);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CareTeamAssignment> listActiveClinicianPatients(Long clinicianId) {
        log.debug("Listing active patients for clinician ID: {}", clinicianId);
        
        Clinician clinician = clinicianRepository.findById(clinicianId)
                .orElseThrow(() -> new IllegalArgumentException("Clinician not found with ID: " + clinicianId));
        
        return careTeamAssignmentRepository.findByClinician(clinician).stream()
                .filter(a -> a.getStatus() == CareTeamStatus.ACTIVE)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<CareTeamAssignment> getAssignment(Long assignmentId) {
        log.debug("Getting care team assignment by ID: {}", assignmentId);
        return careTeamAssignmentRepository.findById(assignmentId);
    }

    @Override
    public CareTeamAssignment deactivateAssignment(String mrn, Long assignmentId, String reason) {
        log.info("Deactivating care team assignment: ID={}, MRN={}", assignmentId, mrn);
        
        // Validate patient exists
        Patient patient = patientRepository.findByMrn(mrn)
                .orElseThrow(() -> new IllegalArgumentException("Patient not found with MRN: " + mrn));

        // Get assignment
        CareTeamAssignment assignment = careTeamAssignmentRepository.findById(assignmentId)
                .orElseThrow(() -> new IllegalArgumentException("Care team assignment not found with ID: " + assignmentId));

        // Validate assignment belongs to patient
        if (!assignment.getPatient().getPatientId().equals(patient.getPatientId())) {
            throw new IllegalArgumentException("Care team assignment does not belong to patient with MRN: " + mrn);
        }

        // Check if already deactivated
        if (assignment.getStatus() == CareTeamStatus.INACTIVE) {
            throw new IllegalStateException("Care team assignment is already deactivated");
        }

        // Deactivate assignment (not deleted - preserved for history)
        assignment.setStatus(CareTeamStatus.INACTIVE);
        assignment.setDeactivatedAt(Instant.now());
        assignment.setReason(reason); // Update reason with deactivation reason

        CareTeamAssignment saved = careTeamAssignmentRepository.save(assignment);
        
        // Audit log
        auditLogger.logCareTeamDeactivation(mrn, assignment.getClinician().getClinicianId(), reason);
        log.info("Care team assignment deactivated successfully: ID={}", assignmentId);
        
        return saved;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isClinicianOnActiveCareTeam(String mrn, Long clinicianId) {
        log.debug("Checking if clinician {} is on active care team for MRN: {}", clinicianId, mrn);
        
        try {
            Patient patient = patientRepository.findByMrn(mrn)
                    .orElseThrow(() -> new IllegalArgumentException("Patient not found with MRN: " + mrn));
            
            Clinician clinician = clinicianRepository.findById(clinicianId)
                    .orElseThrow(() -> new IllegalArgumentException("Clinician not found with ID: " + clinicianId));
            
            return careTeamAssignmentRepository.existsByPatientAndClinicianAndStatus(
                    patient, clinician, CareTeamStatus.ACTIVE);
        } catch (IllegalArgumentException e) {
            log.warn("Patient or clinician not found when checking care team membership", e);
            return false;
        }
    }

    @Override
    @Transactional(readOnly = true)
    public boolean hasActiveAssignment(Long patientId, Long clinicianId) {
        log.debug("Checking active assignment for patient ID: {} and clinician ID: {}", patientId, clinicianId);
        
        try {
            Patient patient = patientRepository.findById(patientId)
                    .orElseThrow(() -> new IllegalArgumentException("Patient not found with ID: " + patientId));
            
            Clinician clinician = clinicianRepository.findById(clinicianId)
                    .orElseThrow(() -> new IllegalArgumentException("Clinician not found with ID: " + clinicianId));
            
            return careTeamAssignmentRepository.existsByPatientAndClinicianAndStatus(
                    patient, clinician, CareTeamStatus.ACTIVE);
        } catch (IllegalArgumentException e) {
            log.warn("Patient or clinician not found when checking active assignment", e);
            return false;
        }
    }

    @Override
    public void validateClinicianAccess(String mrn, Long clinicianId) {
        log.debug("Validating clinician access: ClinicianID={}, MRN={}", clinicianId, mrn);
        
        if (!isClinicianOnActiveCareTeam(mrn, clinicianId)) {
            log.warn("Access denied: Clinician {} is not on active care team for patient MRN: {}", 
                    clinicianId, mrn);
            throw new SecurityException(
                    "Clinician is not authorized to access this patient's data. " +
                    "Clinician must be an active member of the patient's care team.");
        }
        
        log.debug("Clinician access validated successfully");
    }
}
