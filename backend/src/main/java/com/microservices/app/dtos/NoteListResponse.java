package com.microservices.app.dtos;

import com.microservices.app.models.NoteStatus;
import com.microservices.app.models.NoteType;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * Lightweight note response for list views.
 * Omits full content for safer browsing.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class NoteListResponse {

    private Long id;
    private NoteType type;
    private NoteStatus status;
    private Instant createdAt;
    private Instant signedAt;
    private Long clinicianId;
    private Long appointmentId;
}
