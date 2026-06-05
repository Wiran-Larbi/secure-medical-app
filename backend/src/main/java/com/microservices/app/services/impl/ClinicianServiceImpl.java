package com.microservices.app.services.impl;

import com.microservices.app.logging.SecurityAuditLogger;
import com.microservices.app.models.Clinician;
import com.microservices.app.models.ClinicianType;
import com.microservices.app.repositories.ClinicianRepository;
import com.microservices.app.services.ClinicianService;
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
public class ClinicianServiceImpl implements ClinicianService {

    private final ClinicianRepository clinicianRepository;
    private final SecurityAuditLogger auditLogger;

    @Override
    public Clinician registerClinician(Clinician clinician) {
        log.info("Registering new clinician with license number: {}", clinician.getLicenseNumber());
        
        // Validate license number uniqueness
        if (existsByLicenseNumber(clinician.getLicenseNumber())) {
            throw new IllegalArgumentException("License number already exists: " + clinician.getLicenseNumber());
        }

        Clinician saved = clinicianRepository.save(clinician);
        
        // Audit log
        auditLogger.logClinicianRegistered(saved.getClinicianId(), saved.getLicenseNumber());
        log.info("Clinician registered successfully: ID={}, License={}", 
                saved.getClinicianId(), saved.getLicenseNumber());
        
        return saved;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Clinician> getClinicianById(Long clinicianId) {
        log.debug("Getting clinician by ID: {}", clinicianId);
        return clinicianRepository.findById(clinicianId);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Clinician> getClinicianByLicenseNumber(String licenseNumber) {
        log.debug("Getting clinician by license number: {}", licenseNumber);
        return clinicianRepository.findByLicenseNumber(licenseNumber);
    }

    @Override
    public Clinician updateClinician(Long clinicianId, Clinician updatedClinician) {
        log.info("Updating clinician: {}", clinicianId);
        
        Clinician existing = clinicianRepository.findById(clinicianId)
                .orElseThrow(() -> new IllegalArgumentException("Clinician not found with ID: " + clinicianId));

        // Validate license number uniqueness if changed
        if (!existing.getLicenseNumber().equals(updatedClinician.getLicenseNumber())) {
            if (existsByLicenseNumber(updatedClinician.getLicenseNumber())) {
                throw new IllegalArgumentException("License number already exists: " + 
                        updatedClinician.getLicenseNumber());
            }
        }

        // Update fields
        existing.setFirstName(updatedClinician.getFirstName());
        existing.setLastName(updatedClinician.getLastName());
        existing.setType(updatedClinician.getType());
        existing.setLicenseNumber(updatedClinician.getLicenseNumber());
        existing.setSpecialty(updatedClinician.getSpecialty());
        existing.setDepartment(updatedClinician.getDepartment());

        Clinician saved = clinicianRepository.save(existing);
        
        // Audit log
        auditLogger.logClinicianUpdated(clinicianId, saved.getLicenseNumber());
        log.info("Clinician updated successfully: ID={}", clinicianId);
        
        return saved;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Clinician> searchClinicians(String specialty, String department, ClinicianType type) {
        log.debug("Searching clinicians: specialty={}, department={}, type={}", specialty, department, type);
        
        // If all filters are null, return all clinicians
        if (specialty == null && department == null && type == null) {
            return clinicianRepository.findAll();
        }

        // Apply filters using query methods or specifications
        // For now, using a simple approach - can be optimized with Specifications
        List<Clinician> clinicians = clinicianRepository.findAll();
        
        return clinicians.stream()
                .filter(c -> specialty == null || specialty.equalsIgnoreCase(c.getSpecialty()))
                .filter(c -> department == null || department.equalsIgnoreCase(c.getDepartment()))
                .filter(c -> type == null || type == c.getType())
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Clinician> getAllClinicians() {
        log.debug("Getting all clinicians");
        return clinicianRepository.findAll();
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsById(Long clinicianId) {
        return clinicianRepository.existsById(clinicianId);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsByLicenseNumber(String licenseNumber) {
        return clinicianRepository.existsByLicenseNumber(licenseNumber);
    }
}
