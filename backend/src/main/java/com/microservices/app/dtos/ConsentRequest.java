package com.microservices.app.dtos;

import com.microservices.app.models.ConsentType;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ConsentRequest {

    @NotNull(message = "Consent type is required")
    private ConsentType type;

    private boolean granted;

    private String witness;
}
