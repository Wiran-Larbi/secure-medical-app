package com.microservices.app.controllers;

import com.microservices.app.dtos.*;
import com.microservices.app.models.LabOrder;
import com.microservices.app.models.LabResult;
import com.microservices.app.models.OrderPriority;
import com.microservices.app.services.LabOrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/patients/{mrn}/lab-orders")
@RequiredArgsConstructor
@Slf4j
@Validated
@Tag(name = "Lab Orders", description = "Lab order and result management with correction tracking")
@SecurityRequirement(name = "bearerAuth")
public class LabOrderController {

    private final LabOrderService labOrderService;

    @Operation(
            summary = "Place lab order",
            description = "Place a new lab order for a patient. Medical record must not be archived. Clinical reason is required."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "201",
                    description = "Lab order placed successfully",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = LabOrderResponse.class))
            ),
            @ApiResponse(responseCode = "400", description = "Invalid request data or medical record archived"),
            @ApiResponse(responseCode = "401", description = "Unauthorized - authentication required"),
            @ApiResponse(responseCode = "403", description = "Forbidden - insufficient permissions"),
            @ApiResponse(responseCode = "404", description = "Patient or clinician not found")
    })
    @PostMapping
    public ResponseEntity<LabOrderResponse> placeLabOrder(
            @Parameter(description = "Patient Medical Record Number", example = "MRN-2024-001", required = true)
            @PathVariable String mrn,
            @Valid @RequestBody LabOrderRequest request) {
        
        log.info("Placing lab order for MRN: {}, test: {}, priority: {}, clinician ID: {}", 
                mrn, request.getTestName(), request.getPriority(), request.getClinicianId());

        // Create lab order entity from DTO
        LabOrder labOrder = new LabOrder();
        labOrder.setTestName(request.getTestName());
        labOrder.setClinicalReason(request.getClinicalReason());
        labOrder.setPriority(request.getPriority());
        // Clinician will be set by service

        // Place lab order
        LabOrder savedLabOrder = labOrderService.placeLabOrder(mrn, labOrder);

        // Build response (no result yet)
        LabOrderResponse response = new LabOrderResponse(
                savedLabOrder.getId(),
                savedLabOrder.getTestName(),
                savedLabOrder.getClinicalReason(),
                savedLabOrder.getPriority(),
                savedLabOrder.getOrderedAt(),
                savedLabOrder.getClinician().getClinicianId(),
                null // No result yet
        );

        log.info("Lab order placed successfully: ID={}, MRN={}, test: {}", 
                savedLabOrder.getId(), mrn, savedLabOrder.getTestName());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @Operation(
            summary = "List lab orders",
            description = "Retrieve all lab orders for a patient with optional filters for priority and pending status"
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Lab orders retrieved successfully",
                    content = @Content(
                            mediaType = "application/json",
                            array = @ArraySchema(schema = @Schema(implementation = LabOrderListResponse.class))
                    )
            ),
            @ApiResponse(responseCode = "401", description = "Unauthorized - authentication required"),
            @ApiResponse(responseCode = "403", description = "Forbidden - insufficient permissions"),
            @ApiResponse(responseCode = "404", description = "Patient not found")
    })
    @GetMapping
    public ResponseEntity<List<LabOrderListResponse>> listLabOrders(
            @Parameter(description = "Patient Medical Record Number", example = "MRN-2024-001", required = true)
            @PathVariable String mrn,
            @Parameter(description = "Filter by order priority")
            @RequestParam(required = false) OrderPriority priority,
            @Parameter(description = "Filter by status (use 'PENDING' for orders without results)", example = "PENDING")
            @RequestParam(required = false) String status) {
        
        log.info("Listing lab orders for MRN: {}, priority: {}, status: {}", mrn, priority, status);

        List<LabOrder> labOrders;

        // Apply filters based on query parameters
        if ("PENDING".equalsIgnoreCase(status)) {
            labOrders = labOrderService.listPendingLabOrders(mrn);
        } else if (priority != null) {
            labOrders = labOrderService.listLabOrdersByPriority(mrn, priority);
        } else {
            labOrders = labOrderService.listLabOrders(mrn);
        }

        // Convert to lightweight list response
        List<LabOrderListResponse> response = labOrders.stream()
                .map(labOrder -> new LabOrderListResponse(
                        labOrder.getId(),
                        labOrder.getTestName(),
                        labOrder.getPriority(),
                        labOrder.getOrderedAt(),
                        labOrder.getClinician().getClinicianId(),
                        labOrder.getResult() != null
                ))
                .collect(Collectors.toList());

        log.debug("Found {} lab orders for MRN: {}", response.size(), mrn);
        return ResponseEntity.ok(response);
    }

    @Operation(
            summary = "Get lab order details",
            description = "Retrieve a specific lab order with its result. Lab result may be null if pending."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Lab order retrieved successfully",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = LabOrderResponse.class))
            ),
            @ApiResponse(responseCode = "401", description = "Unauthorized - authentication required"),
            @ApiResponse(responseCode = "403", description = "Forbidden - insufficient permissions"),
            @ApiResponse(responseCode = "404", description = "Patient or lab order not found")
    })
    @GetMapping("/{id}")
    public ResponseEntity<LabOrderResponse> getLabOrder(
            @Parameter(description = "Patient Medical Record Number", example = "MRN-2024-001", required = true)
            @PathVariable String mrn,
            @Parameter(description = "Lab order ID", example = "1", required = true)
            @PathVariable Long id) {
        
        log.info("Getting lab order ID={} for MRN: {}", id, mrn);

        LabOrder labOrder = labOrderService.getLabOrderById(mrn, id)
                .orElseThrow(() -> new IllegalArgumentException("Lab order not found with ID: " + id));

        // Build result response if result exists
        LabResultResponse resultResponse = null;
        if (labOrder.getResult() != null) {
            LabResult result = labOrder.getResult();
            resultResponse = new LabResultResponse(
                    result.getId(),
                    result.getResultValue(),
                    result.getUnit(),
                    result.getReferenceRange(),
                    result.getStatus(),
                    result.getResultDate(),
                    result.getReportAttachmentUrl()
            );
        }

        // Build order response
        LabOrderResponse response = new LabOrderResponse(
                labOrder.getId(),
                labOrder.getTestName(),
                labOrder.getClinicalReason(),
                labOrder.getPriority(),
                labOrder.getOrderedAt(),
                labOrder.getClinician().getClinicianId(),
                resultResponse
        );

        return ResponseEntity.ok(response);
    }

    @Operation(
            summary = "Record lab result",
            description = "Record a lab result for a lab order. Lab order must not already have a result. Medical record must not be archived."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "201",
                    description = "Lab result recorded successfully",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = LabResultResponse.class))
            ),
            @ApiResponse(responseCode = "400", description = "Invalid request data, result already exists, or medical record archived"),
            @ApiResponse(responseCode = "401", description = "Unauthorized - authentication required"),
            @ApiResponse(responseCode = "403", description = "Forbidden - insufficient permissions"),
            @ApiResponse(responseCode = "404", description = "Patient or lab order not found")
    })
    @PostMapping("/{id}/result")
    public ResponseEntity<LabResultResponse> recordLabResult(
            @Parameter(description = "Patient Medical Record Number", example = "MRN-2024-001", required = true)
            @PathVariable String mrn,
            @Parameter(description = "Lab order ID", example = "1", required = true)
            @PathVariable Long id,
            @Valid @RequestBody LabResultRequest request) {
        
        log.info("Recording lab result for order ID={}, MRN: {}, status: {}", 
                id, mrn, request.getStatus());

        // Create lab result entity from DTO
        LabResult labResult = new LabResult();
        labResult.setResultValue(request.getResultValue());
        labResult.setUnit(request.getUnit());
        labResult.setReferenceRange(request.getReferenceRange());
        labResult.setStatus(request.getStatus());
        labResult.setResultDate(request.getResultDate());
        labResult.setReportAttachmentUrl(request.getReportAttachmentUrl());

        // Record lab result
        LabResult savedResult = labOrderService.recordLabResult(mrn, id, labResult);

        // Build response
        LabResultResponse response = new LabResultResponse(
                savedResult.getId(),
                savedResult.getResultValue(),
                savedResult.getUnit(),
                savedResult.getReferenceRange(),
                savedResult.getStatus(),
                savedResult.getResultDate(),
                savedResult.getReportAttachmentUrl()
        );

        log.info("Lab result recorded successfully: result ID={}, order ID={}, MRN={}", 
                savedResult.getId(), id, mrn);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @Operation(
            summary = "Correct lab result",
            description = "Correct a lab result. Creates a correction instead of overwriting the previous result. Result status becomes CORRECTED."
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Lab result corrected successfully",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = LabResultResponse.class))
            ),
            @ApiResponse(responseCode = "400", description = "Invalid request data or no result to correct"),
            @ApiResponse(responseCode = "401", description = "Unauthorized - authentication required"),
            @ApiResponse(responseCode = "403", description = "Forbidden - insufficient permissions"),
            @ApiResponse(responseCode = "404", description = "Patient or lab order not found")
    })
    @PostMapping("/{id}/result/correct")
    public ResponseEntity<LabResultResponse> correctLabResult(
            @Parameter(description = "Patient Medical Record Number", example = "MRN-2024-001", required = true)
            @PathVariable String mrn,
            @Parameter(description = "Lab order ID", example = "1", required = true)
            @PathVariable Long id,
            @Valid @RequestBody LabResultCorrectionRequest request) {
        
        log.info("Correcting lab result for order ID={}, MRN: {}, reason: {}", 
                id, mrn, request.getCorrectionReason());

        // Create corrected result entity from DTO
        LabResult correctedResult = new LabResult();
        correctedResult.setResultValue(request.getResultValue());
        correctedResult.setUnit(request.getUnit());
        correctedResult.setReferenceRange(request.getReferenceRange());

        // Correct lab result
        LabResult savedResult = labOrderService.correctLabResult(
                mrn,
                id,
                correctedResult,
                request.getCorrectionReason()
        );

        // Build response
        LabResultResponse response = new LabResultResponse(
                savedResult.getId(),
                savedResult.getResultValue(),
                savedResult.getUnit(),
                savedResult.getReferenceRange(),
                savedResult.getStatus(),
                savedResult.getResultDate(),
                savedResult.getReportAttachmentUrl()
        );

        log.info("Lab result corrected successfully: result ID={}, order ID={}, MRN={}", 
                savedResult.getId(), id, mrn);
        return ResponseEntity.ok(response);
    }

    /**
     * Lightweight response for lab order lists.
     * Omits full details for safer browsing.
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    private static class LabOrderListResponse {
        private Long id;
        private String testName;
        private OrderPriority priority;
        private Instant orderedAt;
        private Long clinicianId;
        private boolean hasResult;
    }
}
