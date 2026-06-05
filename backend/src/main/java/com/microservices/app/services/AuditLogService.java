package com.microservices.app.services;

import com.microservices.app.models.AuditLog;
import com.microservices.app.models.Note;

import java.util.List;

public interface AuditLogService {

    void logNoteUpdate(String username, Note note);

    void logNoteDeletion(String username, Long noteId);

    void logNoteCreation(String username, Note note);

    List<AuditLog> getAllAuditLogs();

    List<AuditLog> getAllAuditLogsByNoteId(Long noteId);
}
