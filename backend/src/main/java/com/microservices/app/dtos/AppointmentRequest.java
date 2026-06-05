package com.microservices.app.dtos;

import com.microservices.app.models.AppointmentType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AppointmentRequest {

    @NotBlank(message = "Patient MRN is required")
    private String mrn;

    @NotNull(message = "Clinician ID is required")
    private Long clinicianId;

    @NotNull(message = "Scheduled time is required")
    private Instant scheduledAt;

    @NotNull(message = "Duration is required")
    private int durationMinutes;

    @NotNull(message = "Appointment type is required")
    private AppointmentType type;

    private String chiefComplaint;
}
