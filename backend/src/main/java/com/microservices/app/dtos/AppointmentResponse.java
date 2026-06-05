package com.microservices.app.dtos;

import com.microservices.app.models.AppointmentStatus;
import com.microservices.app.models.AppointmentType;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AppointmentResponse {

    private Long id;
    private String mrn;
    private Long clinicianId;
    private Instant scheduledAt;
    private int durationMinutes;
    private AppointmentType type;
    private AppointmentStatus status;
    private String chiefComplaint;
    private String cancelReason;
    private Instant completedAt;
}
