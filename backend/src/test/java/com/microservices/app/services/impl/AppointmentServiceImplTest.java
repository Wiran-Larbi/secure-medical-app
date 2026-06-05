package com.microservices.app.services.impl;

import com.microservices.app.logging.SecurityAuditLogger;
import com.microservices.app.models.Appointment;
import com.microservices.app.models.AppointmentStatus;
import com.microservices.app.models.Clinician;
import com.microservices.app.models.Patient;
import com.microservices.app.repositories.AppointmentRepository;
import com.microservices.app.repositories.ClinicianRepository;
import com.microservices.app.repositories.PatientRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AppointmentServiceImplTest {

    @Mock
    private AppointmentRepository appointmentRepository;
    @Mock
    private PatientRepository patientRepository;
    @Mock
    private ClinicianRepository clinicianRepository;
    @Mock
    private SecurityAuditLogger auditLogger;

    @InjectMocks
    private AppointmentServiceImpl appointmentService;

    private Patient patient;
    private Clinician clinician;
    private Appointment appointment;

    @BeforeEach
    void setUp() {
        patient = new Patient();
        patient.setPatientId(1L);
        patient.setMrn("MRN123");

        clinician = new Clinician();
        clinician.setClinicianId(1L);

        appointment = new Appointment();
        appointment.setId(1L);
        appointment.setPatient(patient);
        appointment.setClinician(clinician);
        appointment.setScheduledAt(Instant.now().plusSeconds(3600));
        appointment.setStatus(AppointmentStatus.SCHEDULED);
    }

    @Test
    void scheduleAppointment_Success() {
        when(patientRepository.findById(1L)).thenReturn(Optional.of(patient));
        when(clinicianRepository.findById(1L)).thenReturn(Optional.of(clinician));
        when(appointmentRepository.save(any(Appointment.class))).thenReturn(appointment);

        Appointment saved = appointmentService.scheduleAppointment(appointment);

        assertNotNull(saved);
        assertEquals(AppointmentStatus.SCHEDULED, saved.getStatus());
        verify(auditLogger).logAppointmentScheduled(eq("MRN123"), eq(1L), eq(1L), any(Instant.class));
    }

    @Test
    void scheduleAppointment_MissingPatient_ThrowsException() {
        appointment.setPatient(null);
        assertThrows(IllegalArgumentException.class, () -> appointmentService.scheduleAppointment(appointment));
    }

    @Test
    void scheduleAppointment_PastDate_ThrowsException() {
        when(patientRepository.findById(1L)).thenReturn(Optional.of(patient));
        when(clinicianRepository.findById(1L)).thenReturn(Optional.of(clinician));
        
        appointment.setScheduledAt(Instant.now().minusSeconds(3600));
        assertThrows(IllegalArgumentException.class, () -> appointmentService.scheduleAppointment(appointment));
    }

    @Test
    void searchAppointments_Success() {
        when(appointmentRepository.searchAppointments(any(), any(), any(), any()))
                .thenReturn(List.of(appointment));

        List<Appointment> results = appointmentService.searchAppointments(LocalDate.now(), AppointmentStatus.SCHEDULED, 1L, "MRN123");

        assertFalse(results.isEmpty());
        assertEquals(1, results.size());
    }

    @Test
    void getAppointmentById_Success() {
        when(appointmentRepository.findById(1L)).thenReturn(Optional.of(appointment));
        
        Optional<Appointment> result = appointmentService.getAppointmentById(1L);
        
        assertTrue(result.isPresent());
        assertEquals(1L, result.get().getId());
    }

    @Test
    void updateAppointment_Success() {
        when(appointmentRepository.findById(1L)).thenReturn(Optional.of(appointment));
        when(appointmentRepository.save(any(Appointment.class))).thenReturn(appointment);

        Appointment updateReq = new Appointment();
        updateReq.setDurationMinutes(60);

        Appointment updated = appointmentService.updateAppointment(1L, updateReq);

        assertNotNull(updated);
        assertEquals(60, updated.getDurationMinutes());
        verify(auditLogger).logAppointmentUpdated("MRN123", 1L);
    }

    @Test
    void updateAppointment_Completed_ThrowsException() {
        appointment.setStatus(AppointmentStatus.COMPLETED);
        when(appointmentRepository.findById(1L)).thenReturn(Optional.of(appointment));

        Appointment updateReq = new Appointment();
        assertThrows(IllegalStateException.class, () -> appointmentService.updateAppointment(1L, updateReq));
    }

    @Test
    void cancelAppointment_Success() {
        when(appointmentRepository.findById(1L)).thenReturn(Optional.of(appointment));
        when(appointmentRepository.save(any(Appointment.class))).thenReturn(appointment);

        Appointment cancelled = appointmentService.cancelAppointment(1L, "Patient request");

        assertEquals(AppointmentStatus.CANCELLED, cancelled.getStatus());
        assertEquals("Patient request", cancelled.getCancelReason());
        verify(auditLogger).logAppointmentCancelled("MRN123", 1L, "Patient request");
    }

    @Test
    void completeAppointment_Success() {
        when(appointmentRepository.findById(1L)).thenReturn(Optional.of(appointment));
        when(appointmentRepository.save(any(Appointment.class))).thenReturn(appointment);

        Appointment completed = appointmentService.completeAppointment(1L, "All good");

        assertEquals(AppointmentStatus.COMPLETED, completed.getStatus());
        assertNotNull(completed.getCompletedAt());
        verify(auditLogger).logAppointmentCompleted("MRN123", 1L);
    }

    @Test
    void isTimeSlotAvailable_Success() {
        when(appointmentRepository.existsConflictingAppointment(any(), any(), any())).thenReturn(false);
        
        boolean available = appointmentService.isTimeSlotAvailable(1L, Instant.now(), 30);
        
        assertTrue(available);
    }
}
