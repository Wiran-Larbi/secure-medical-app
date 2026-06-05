package com.microservices.app.repositories;

import com.microservices.app.models.Appointment;
import com.microservices.app.models.AppointmentStatus;
import com.microservices.app.models.Clinician;
import com.microservices.app.models.Patient;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@Repository
public interface AppointmentRepository extends JpaRepository<Appointment, Long> {
    
    List<Appointment> findByPatient(Patient patient);
    
    List<Appointment> findByClinician(Clinician clinician);
    
    List<Appointment> findByPatientAndStatus(Patient patient, AppointmentStatus status);
    
    List<Appointment> findByClinicianAndStatus(Clinician clinician, AppointmentStatus status);
    
    @Query("SELECT a FROM Appointment a WHERE " +
           "(:date IS NULL OR CAST(a.scheduledAt AS date) = :date) AND " +
           "(:status IS NULL OR a.status = :status) AND " +
           "(:clinicianId IS NULL OR a.clinician.clinicianId = :clinicianId) AND " +
           "(:mrn IS NULL OR a.patient.mrn = :mrn)")
    List<Appointment> searchAppointments(
        @Param("date") LocalDate date,
        @Param("status") AppointmentStatus status,
        @Param("clinicianId") Long clinicianId,
        @Param("mrn") String mrn
    );
    
    @Query(value = "SELECT CASE WHEN COUNT(*) > 0 THEN true ELSE false END FROM appointments a " +
           "WHERE a.clinician_id = :clinicianId " +
           "AND a.status NOT IN ('CANCELLED', 'COMPLETED') " +
           "AND ((a.scheduled_at <= :endTime AND :startTime < DATE_ADD(a.scheduled_at, INTERVAL a.duration_minutes MINUTE)))",
           nativeQuery = true)
    boolean existsConflictingAppointment(
        @Param("clinicianId") Long clinicianId,
        @Param("startTime") Instant startTime,
        @Param("endTime") Instant endTime
    );
}
