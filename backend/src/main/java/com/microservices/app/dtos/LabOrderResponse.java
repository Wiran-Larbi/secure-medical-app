package com.microservices.app.dtos;

import com.microservices.app.models.OrderPriority;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class LabOrderResponse {

    private Long id;
    private String testName;
    private String clinicalReason;
    private OrderPriority priority;
    private Instant orderedAt;
    private Long clinicianId;
    private LabResultResponse result;
}
