package com.microservices.app.repositories;

import com.microservices.app.models.AuditLog;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class AuditLogRepositoryTest extends RepositoryTestContainerBase {

    @Autowired
    private AuditLogRepository auditLogRepository;

    @Test
    void findByNoteIdReturnsLogsForThatNote() {
        auditLogRepository.save(log(10L, "CREATE"));
        auditLogRepository.save(log(20L, "CREATE"));
        auditLogRepository.saveAndFlush(log(10L, "UPDATE"));

        assertThat(auditLogRepository.findByNoteId(10L))
                .extracting(AuditLog::getAction)
                .containsExactlyInAnyOrder("CREATE", "UPDATE");
    }

    @Test
    void findByNoteIdReturnsEmptyListForUnknownNote() {
        auditLogRepository.saveAndFlush(log(10L, "CREATE"));

        assertThat(auditLogRepository.findByNoteId(99L)).isEmpty();
    }

    private static AuditLog log(Long noteId, String action) {
        AuditLog log = new AuditLog();
        log.setNoteId(noteId);
        log.setAction(action);
        log.setUsername("alice");
        log.setNoteContent("content");
        log.setTimestamp(LocalDateTime.now());
        return log;
    }
}
