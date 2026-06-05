package com.microservices.app.services.impl;

import com.microservices.app.models.Note;
import com.microservices.app.repositories.NoteRepository;
import com.microservices.app.services.AuditLogService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class NoteServiceImplTest {

    @Mock
    private NoteRepository noteRepository;

    @Mock
    private AuditLogService auditLogService;

    @InjectMocks
    private NoteServiceImpl noteService;

    @Test
    void testCreateNoteForUser() {
        String username = "testuser";
        String content = "Test note content";
        Note note = new Note();
        note.setId(1L);
        note.setContent(content);
        note.setOwnerUsername(username);

        when(noteRepository.save(any(Note.class))).thenReturn(note);

        Note createdNote = noteService.createNoteForUser(username, content);

        assertNotNull(createdNote);
        assertEquals(content, createdNote.getContent());
        assertEquals(username, createdNote.getOwnerUsername());
        verify(auditLogService, times(1)).logNoteCreation(eq(username), any(Note.class));
        verify(noteRepository, times(1)).save(any(Note.class));
    }

    @Test
    void testUpdateNoteForUser() {
        Long noteId = 1L;
        String username = "testuser";
        String newContent = "Updated content";

        Note existingNote = new Note();
        existingNote.setId(noteId);
        existingNote.setContent("Old content");
        existingNote.setOwnerUsername(username);

        when(noteRepository.findById(noteId)).thenReturn(Optional.of(existingNote));
        when(noteRepository.save(any(Note.class))).thenReturn(existingNote);

        Note updatedNote = noteService.updateNoteForUser(noteId, newContent, username);

        assertNotNull(updatedNote);
        assertEquals(newContent, updatedNote.getContent());
        assertEquals(username, updatedNote.getOwnerUsername());
        verify(auditLogService, times(1)).logNoteUpdate(eq(username), any(Note.class));
        verify(noteRepository, times(1)).save(existingNote);
    }

    @Test
    void testUpdateNoteForUserNotFound() {
        Long noteId = 1L;
        when(noteRepository.findById(noteId)).thenReturn(Optional.empty());

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            noteService.updateNoteForUser(noteId, "content", "username");
        });

        assertEquals("Note not found", exception.getMessage());
        verify(noteRepository, never()).save(any(Note.class));
    }

    @Test
    void testDeleteNoteForUser() {
        Long noteId = 1L;
        String username = "testuser";

        Note existingNote = new Note();
        existingNote.setId(noteId);
        existingNote.setOwnerUsername(username);

        when(noteRepository.findById(noteId)).thenReturn(Optional.of(existingNote));

        noteService.deleteNoteForUser(noteId, username);

        verify(auditLogService, times(1)).logNoteDeletion(username, noteId);
        verify(noteRepository, times(1)).deleteById(noteId);
    }

    @Test
    void testDeleteNoteForUserNotFound() {
        Long noteId = 1L;
        when(noteRepository.findById(noteId)).thenReturn(Optional.empty());

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            noteService.deleteNoteForUser(noteId, "username");
        });

        assertEquals("Note not found", exception.getMessage());
        verify(noteRepository, never()).deleteById(anyLong());
    }

    @Test
    void testGetNotesForUser() {
        String username = "testuser";
        Note note1 = new Note();
        note1.setId(1L);
        note1.setOwnerUsername(username);

        Note note2 = new Note();
        note2.setId(2L);
        note2.setOwnerUsername(username);

        when(noteRepository.findByOwnerUsername(username)).thenReturn(Arrays.asList(note1, note2));

        List<Note> notes = noteService.getNotesForUser(username);

        assertNotNull(notes);
        assertEquals(2, notes.size());
        verify(noteRepository, times(1)).findByOwnerUsername(username);
    }
}
