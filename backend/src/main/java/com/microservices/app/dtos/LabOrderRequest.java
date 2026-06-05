package com.microservices.app.dtos;

import com.microservices.app.models.OrderPriority;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class LabOrderRequest {

    @NotNull(message = "Clinician ID is required")
    private Long clinicianId;

    @NotBlank(message = "Test name is required")
    private String testName;

    @NotBlank(message = "Clinical reason is required")
    private String clinicalReason;

    @NotNull(message = "Priority is required")
    private OrderPriority priority;
}
