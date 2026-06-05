package com.microservices.app.services;

import com.microservices.app.models.Appointment;
import com.microservices.app.models.AppointmentStatus;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Service interface for Appointment scheduling, cancellation, and completion.
 * Handles appointment lifecycle management with status tracking.
 */
public interface AppointmentService {

    /**
     * Schedule a new appointment.
     * Clinician should be active on the patient's care team or assigned during scheduling.
     * Appointment cannot be scheduled in the past.
     * Appointment starts as SCHEDULED.
     *
     * @param appointment the appointment to schedule
     * @return the created appointment
     * @throws IllegalArgumentException if patient or clinician not found, or scheduled time is in the past
     */
    Appointment scheduleAppointment(Appointment appointment);

    /**
     * Search appointments by various criteria.
     * All parameters are optional filters.
     *
     * @param date filter by date (optional)
     * @param status filter by status (optional)
     * @param clinicianId filter by clinician (optional)
     * @param mrn filter by patient MRN (optional)
     * @return list of appointments matching the criteria
     */
    List<Appointment> searchAppointments(LocalDate date, AppointmentStatus status, 
                                        Long clinicianId, String mrn);

    /**
     * Get a specific appointment by ID.
     *
     * @param appointmentId the appointment ID
     * @return Optional containing the appointment if found
     */
    Optional<Appointment> getAppointmentById(Long appointmentId);

    /**
     * Reschedule or update an appointment.
     * Completed or cancelled appointments cannot be rescheduled.
     * New schedule cannot be in the past.
     *
     * @param appointmentId the appointment ID
     * @param updatedAppointment the appointment with updated information
     * @return the updated appointment
     * @throws IllegalArgumentException if appointment not found or new time is in the past
     * @throws IllegalStateException if appointment is completed or cancelled
     */
    Appointment updateAppointment(Long appointmentId, Appointment updatedAppointment);

    /**
     * Cancel an appointment.
     * Cancel reason is required.
     * Completed appointments cannot be cancelled.
     * Cancelled appointments are retained for scheduling and billing history.
     *
     * @param appointmentId the appointment ID
     * @param cancelReason the reason for cancellation
     * @return the cancelled appointment
     * @throws IllegalArgumentException if appointment not found or cancel reason missing
     * @throws IllegalStateException if appointment is already completed
     */
    Appointment cancelAppointment(Long appointmentId, String cancelReason);

    /**
     * Complete an appointment.
     * Appointment must not already be cancelled or completed.
     * May trigger or require clinical note creation.
     *
     * @param appointmentId the appointment ID
     * @param completionNote optional completion note
     * @return the completed appointment
     * @throws IllegalArgumentException if appointment not found
     * @throws IllegalStateException if appointment is already cancelled or completed
     */
    Appointment completeAppointment(Long appointmentId, String completionNote);

    /**
     * List all appointments for a patient.
     *
     * @param mrn the patient's MRN
     * @return list of appointments
     * @throws IllegalArgumentException if patient not found
     */
    List<Appointment> listPatientAppointments(String mrn);

    /**
     * List all appointments for a clinician.
     *
     * @param clinicianId the clinician's ID
     * @return list of appointments
     * @throws IllegalArgumentException if clinician not found
     */
    List<Appointment> listClinicianAppointments(Long clinicianId);

    /**
     * List appointments for a patient filtered by status.
     *
     * @param mrn the patient's MRN
     * @param status the appointment status to filter by
     * @return list of appointments matching the status
     * @throws IllegalArgumentException if patient not found
     */
    List<Appointment> listPatientAppointmentsByStatus(String mrn, AppointmentStatus status);

    /**
     * List appointments for a clinician filtered by status.
     *
     * @param clinicianId the clinician's ID
     * @param status the appointment status to filter by
     * @return list of appointments matching the status
     * @throws IllegalArgumentException if clinician not found
     */
    List<Appointment> listClinicianAppointmentsByStatus(Long clinicianId, AppointmentStatus status);

    /**
     * Check if an appointment time slot is available for a clinician.
     *
     * @param clinicianId the clinician's ID
     * @param scheduledAt the proposed appointment time
     * @param durationMinutes the appointment duration
     * @return true if slot is available, false otherwise
     */
    boolean isTimeSlotAvailable(Long clinicianId, Instant scheduledAt, int durationMinutes);
}
