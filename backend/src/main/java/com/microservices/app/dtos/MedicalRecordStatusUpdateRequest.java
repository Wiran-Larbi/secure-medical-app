package com.microservices.app.dtos;

import com.microservices.app.models.RecordStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class MedicalRecordStatusUpdateRequest {

    @NotNull(message = "Status is required")
    private RecordStatus status;

    @NotBlank(message = "Reason is required")
    private String reason;
}
