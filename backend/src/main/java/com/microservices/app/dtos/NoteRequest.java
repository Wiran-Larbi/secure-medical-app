package com.microservices.app.dtos;

import com.microservices.app.models.NoteType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class NoteRequest {

    @NotNull(message = "Note type is required")
    private NoteType type;

    @NotBlank(message = "Content is required")
    private String content;

    @NotNull(message = "Clinician ID is required")
    private Long clinicianId;

    private Long appointmentId;
}
