package com.microservices.app.security.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class NoteRequest {
    
    @NotBlank(message = "Note content is required")
    @Size(min = 1, max = 5000, message = "Note content must be between 1 and 5000 characters")
    private String content;
}
