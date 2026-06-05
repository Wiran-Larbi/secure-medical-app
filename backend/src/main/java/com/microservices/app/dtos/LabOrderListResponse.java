package com.microservices.app.dtos;

import com.microservices.app.models.OrderPriority;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * Lightweight lab order response for list views.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class LabOrderListResponse {

    private Long id;
    private String testName;
    private OrderPriority priority;
    private Instant orderedAt;
    private Long clinicianId;
    private boolean hasResult;
}
