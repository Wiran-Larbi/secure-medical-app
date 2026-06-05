package com.microservices.app.services.impl;

import com.microservices.app.models.AuditLog;
import com.microservices.app.models.Note;
import com.microservices.app.repositories.AuditLogRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuditLogServiceImplTest {

    @Mock
    private AuditLogRepository auditLogRepository;

    @InjectMocks
    private AuditLogServiceImpl auditLogService;

    @Test
    void logNoteCreationSavesCreateAuditLog() {
        Note note = note(42L, "content");

        auditLogService.logNoteCreation("alice", note);

        AuditLog saved = captureSavedLog();
        assertThat(saved.getAction()).isEqualTo("CREATE");
        assertThat(saved.getUsername()).isEqualTo("alice");
        assertThat(saved.getNoteId()).isEqualTo(42L);
        assertThat(saved.getNoteContent()).isEqualTo("content");
        assertThat(saved.getTimestamp()).isBeforeOrEqualTo(LocalDateTime.now());
    }

    @Test
    void logNoteUpdateSavesUpdateAuditLog() {
        Note note = note(42L, "updated");

        auditLogService.logNoteUpdate("alice", note);

        AuditLog saved = captureSavedLog();
        assertThat(saved.getAction()).isEqualTo("UPDATE");
        assertThat(saved.getUsername()).isEqualTo("alice");
        assertThat(saved.getNoteId()).isEqualTo(42L);
        assertThat(saved.getNoteContent()).isEqualTo("updated");
    }

    @Test
    void logNoteDeletionSavesDeleteAuditLog() {
        auditLogService.logNoteDeletion("alice", 42L);

        AuditLog saved = captureSavedLog();
        assertThat(saved.getAction()).isEqualTo("DELETE");
        assertThat(saved.getUsername()).isEqualTo("alice");
        assertThat(saved.getNoteId()).isEqualTo(42L);
        assertThat(saved.getNoteContent()).isNull();
    }

    @Test
    void getAllAuditLogsReturnsRepositoryResults() {
        List<AuditLog> logs = List.of(new AuditLog(), new AuditLog());
        when(auditLogRepository.findAll()).thenReturn(logs);

        List<AuditLog> result = auditLogService.getAllAuditLogs();

        assertThat(result).containsExactlyElementsOf(logs);
    }

    @Test
    void getAllAuditLogsByNoteIdReturnsRepositoryResults() {
        List<AuditLog> logs = List.of(new AuditLog());
        when(auditLogRepository.findByNoteId(42L)).thenReturn(logs);

        List<AuditLog> result = auditLogService.getAllAuditLogsByNoteId(42L);

        assertThat(result).containsExactlyElementsOf(logs);
    }

    private AuditLog captureSavedLog() {
        ArgumentCaptor<AuditLog> captor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository).save(captor.capture());
        return captor.getValue();
    }

    private static Note note(Long id, String content) {
        Note note = new Note();
        note.setId(id);
        note.setContent(content);
        return note;
    }
}
