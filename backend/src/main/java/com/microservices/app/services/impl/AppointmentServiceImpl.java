package com.microservices.app.services.impl;

import com.microservices.app.logging.SecurityAuditLogger;
import com.microservices.app.models.Appointment;
import com.microservices.app.models.AppointmentStatus;
import com.microservices.app.models.Clinician;
import com.microservices.app.models.Patient;
import com.microservices.app.repositories.AppointmentRepository;
import com.microservices.app.repositories.ClinicianRepository;
import com.microservices.app.repositories.PatientRepository;
import com.microservices.app.services.AppointmentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class AppointmentServiceImpl implements AppointmentService {

    private final AppointmentRepository appointmentRepository;
    private final PatientRepository patientRepository;
    private final ClinicianRepository clinicianRepository;
    private final SecurityAuditLogger auditLogger;

    @Override
    public Appointment scheduleAppointment(Appointment appointment) {
        log.info("Scheduling appointment for patient MRN: {}", 
                appointment.getPatient() != null ? appointment.getPatient().getMrn() : "unknown");
        
        // Validate patient exists
        if (appointment.getPatient() == null) {
            throw new IllegalArgumentException("Patient is required for appointment");
        }
        Patient patient = patientRepository.findById(appointment.getPatient().getPatientId())
                .orElseThrow(() -> new IllegalArgumentException("Patient not found"));

        // Validate clinician exists
        if (appointment.getClinician() == null) {
            throw new IllegalArgumentException("Clinician is required for appointment");
        }
        Clinician clinician = clinicianRepository.findById(appointment.getClinician().getClinicianId())
                .orElseThrow(() -> new IllegalArgumentException("Clinician not found"));

        // Appointment cannot be scheduled in the past
        if (appointment.getScheduledAt().isBefore(Instant.now())) {
            throw new IllegalArgumentException("Appointment cannot be scheduled in the past");
        }

        // Set default values
        appointment.setPatient(patient);
        appointment.setClinician(clinician);
        appointment.setStatus(AppointmentStatus.SCHEDULED);

        Appointment saved = appointmentRepository.save(appointment);
        
        // Audit log
        auditLogger.logAppointmentScheduled(patient.getMrn(), saved.getId(), 
                clinician.getClinicianId(), appointment.getScheduledAt());
        log.info("Appointment scheduled successfully: ID={}, MRN={}", 
                saved.getId(), patient.getMrn());
        
        return saved;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Appointment> searchAppointments(LocalDate date, AppointmentStatus status, 
                                               Long clinicianId, String mrn) {
        log.debug("Searching appointments with filters - Date: {}, Status: {}, ClinicianID: {}, MRN: {}", 
                date, status, clinicianId, mrn);
        
        return appointmentRepository.searchAppointments(date, status, clinicianId, mrn);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Appointment> getAppointmentById(Long appointmentId) {
        log.debug("Getting appointment by ID: {}", appointmentId);
        return appointmentRepository.findById(appointmentId);
    }

    @Override
    public Appointment updateAppointment(Long appointmentId, Appointment updatedAppointment) {
        log.info("Updating appointment: ID={}", appointmentId);
        
        // Get existing appointment
        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new IllegalArgumentException("Appointment not found with ID: " + appointmentId));

        // Completed or cancelled appointments cannot be rescheduled
        if (appointment.getStatus() == AppointmentStatus.COMPLETED) {
            throw new IllegalStateException("Completed appointments cannot be rescheduled");
        }
        if (appointment.getStatus() == AppointmentStatus.CANCELLED) {
            throw new IllegalStateException("Cancelled appointments cannot be rescheduled");
        }

        // New schedule cannot be in the past
        if (updatedAppointment.getScheduledAt() != null && 
            updatedAppointment.getScheduledAt().isBefore(Instant.now())) {
            throw new IllegalArgumentException("Appointment cannot be rescheduled to the past");
        }

        // Update fields
        if (updatedAppointment.getScheduledAt() != null) {
            appointment.setScheduledAt(updatedAppointment.getScheduledAt());
        }
        if (updatedAppointment.getDurationMinutes() != 0) {
            appointment.setDurationMinutes(updatedAppointment.getDurationMinutes());
        }
        if (updatedAppointment.getType() != null) {
            appointment.setType(updatedAppointment.getType());
        }
        if (updatedAppointment.getChiefComplaint() != null) {
            appointment.setChiefComplaint(updatedAppointment.getChiefComplaint());
        }

        Appointment saved = appointmentRepository.save(appointment);
        
        // Audit log
        auditLogger.logAppointmentUpdated(appointment.getPatient().getMrn(), appointmentId);
        log.info("Appointment updated successfully: ID={}", appointmentId);
        
        return saved;
    }

    @Override
    public Appointment cancelAppointment(Long appointmentId, String cancelReason) {
        log.info("Cancelling appointment: ID={}", appointmentId);
        
        // Validate cancel reason is required
        if (cancelReason == null || cancelReason.trim().isEmpty()) {
            throw new IllegalArgumentException("Cancel reason is required");
        }

        // Get existing appointment
        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new IllegalArgumentException("Appointment not found with ID: " + appointmentId));

        // Completed appointments cannot be cancelled
        if (appointment.getStatus() == AppointmentStatus.COMPLETED) {
            throw new IllegalStateException("Completed appointments cannot be cancelled");
        }

        // Cancel appointment (retained for scheduling and billing history)
        appointment.setStatus(AppointmentStatus.CANCELLED);
        appointment.setCancelReason(cancelReason);

        Appointment saved = appointmentRepository.save(appointment);
        
        // Audit log
        auditLogger.logAppointmentCancelled(appointment.getPatient().getMrn(), 
                appointmentId, cancelReason);
        log.info("Appointment cancelled successfully: ID={}", appointmentId);
        
        return saved;
    }

    @Override
    public Appointment completeAppointment(Long appointmentId, String completionNote) {
        log.info("Completing appointment: ID={}", appointmentId);
        
        // Get existing appointment
        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new IllegalArgumentException("Appointment not found with ID: " + appointmentId));

        // Appointment must not already be cancelled or completed
        if (appointment.getStatus() == AppointmentStatus.CANCELLED) {
            throw new IllegalStateException("Cancelled appointments cannot be completed");
        }
        if (appointment.getStatus() == AppointmentStatus.COMPLETED) {
            throw new IllegalStateException("Appointment is already completed");
        }

        // Complete appointment
        appointment.setStatus(AppointmentStatus.COMPLETED);
        appointment.setCompletedAt(Instant.now());
        if (completionNote != null) {
            appointment.setCompletionNote(completionNote);
        }

        Appointment saved = appointmentRepository.save(appointment);
        
        // Audit log
        auditLogger.logAppointmentCompleted(appointment.getPatient().getMrn(), appointmentId);
        log.info("Appointment completed successfully: ID={}", appointmentId);
        
        return saved;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Appointment> listPatientAppointments(String mrn) {
        log.debug("Listing appointments for patient MRN: {}", mrn);
        
        Patient patient = patientRepository.findByMrn(mrn)
                .orElseThrow(() -> new IllegalArgumentException("Patient not found with MRN: " + mrn));
        
        return appointmentRepository.findByPatient(patient);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Appointment> listClinicianAppointments(Long clinicianId) {
        log.debug("Listing appointments for clinician ID: {}", clinicianId);
        
        Clinician clinician = clinicianRepository.findById(clinicianId)
                .orElseThrow(() -> new IllegalArgumentException("Clinician not found with ID: " + clinicianId));
        
        return appointmentRepository.findByClinician(clinician);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Appointment> listPatientAppointmentsByStatus(String mrn, AppointmentStatus status) {
        log.debug("Listing appointments by status {} for patient MRN: {}", status, mrn);
        
        Patient patient = patientRepository.findByMrn(mrn)
                .orElseThrow(() -> new IllegalArgumentException("Patient not found with MRN: " + mrn));
        
        return appointmentRepository.findByPatientAndStatus(patient, status);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Appointment> listClinicianAppointmentsByStatus(Long clinicianId, AppointmentStatus status) {
        log.debug("Listing appointments by status {} for clinician ID: {}", status, clinicianId);
        
        Clinician clinician = clinicianRepository.findById(clinicianId)
                .orElseThrow(() -> new IllegalArgumentException("Clinician not found with ID: " + clinicianId));
        
        return appointmentRepository.findByClinicianAndStatus(clinician, status);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isTimeSlotAvailable(Long clinicianId, Instant scheduledAt, int durationMinutes) {
        log.debug("Checking time slot availability for clinician ID: {}, Time: {}, Duration: {} min", 
                clinicianId, scheduledAt, durationMinutes);
        
        // Calculate end time
        Instant endTime = scheduledAt.plusMillis(durationMinutes * 60L * 1000L);
        
        // Check for conflicting appointments
        boolean hasConflict = appointmentRepository.existsConflictingAppointment(
                clinicianId, scheduledAt, endTime);
        
        return !hasConflict;
    }
}
