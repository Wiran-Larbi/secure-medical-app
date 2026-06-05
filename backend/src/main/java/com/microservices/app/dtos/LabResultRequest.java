package com.microservices.app.dtos;

import com.microservices.app.models.ResultStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class LabResultRequest {

    @NotBlank(message = "Result value is required")
    private String resultValue;

    @NotBlank(message = "Unit is required")
    private String unit;

    private String referenceRange;

    @NotNull(message = "Status is required")
    private ResultStatus status;

    @NotNull(message = "Result date is required")
    private Instant resultDate;

    private String reportAttachmentUrl;
}
