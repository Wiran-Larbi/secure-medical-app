package com.microservices.app.services;

import com.microservices.app.models.LabOrder;
import com.microservices.app.models.LabResult;
import com.microservices.app.models.OrderPriority;

import java.util.List;
import java.util.Optional;

/**
 * Service interface for Lab Order ordering, results, and corrections.
 * Handles laboratory test orders and results with correction tracking.
 */
public interface LabOrderService {

    /**
     * Place a new lab order.
     * Medical record must not be archived.
     * Clinical reason is required.
     *
     * @param mrn the patient's MRN
     * @param labOrder the lab order to place
     * @return the created lab order
     * @throws IllegalArgumentException if patient, clinician, or record not found, or clinical reason missing
     * @throws IllegalStateException if medical record is archived
     * @throws SecurityException if clinician is not authorized
     */
    LabOrder placeLabOrder(String mrn, LabOrder labOrder);

    /**
     * List all lab orders for a patient.
     *
     * @param mrn the patient's MRN
     * @return list of all lab orders
     * @throws IllegalArgumentException if patient not found
     */
    List<LabOrder> listLabOrders(String mrn);

    /**
     * List lab orders filtered by priority.
     *
     * @param mrn the patient's MRN
     * @param priority the order priority to filter by
     * @return list of lab orders matching the priority
     * @throws IllegalArgumentException if patient not found
     */
    List<LabOrder> listLabOrdersByPriority(String mrn, OrderPriority priority);

    /**
     * List pending lab orders (orders without results).
     *
     * @param mrn the patient's MRN
     * @return list of pending lab orders
     * @throws IllegalArgumentException if patient not found
     */
    List<LabOrder> listPendingLabOrders(String mrn);

    /**
     * Get a specific lab order with its result.
     *
     * @param mrn the patient's MRN
     * @param labOrderId the lab order ID
     * @return Optional containing the lab order if found
     * @throws IllegalArgumentException if lab order does not belong to patient
     */
    Optional<LabOrder> getLabOrderById(String mrn, Long labOrderId);

    /**
     * Record a lab result for a lab order.
     * Lab order must not already have a result.
     * Medical record must not be archived.
     *
     * @param mrn the patient's MRN
     * @param labOrderId the lab order ID
     * @param labResult the lab result to record
     * @return the created lab result
     * @throws IllegalArgumentException if patient or lab order not found, or result already exists
     * @throws IllegalStateException if medical record is archived
     */
    LabResult recordLabResult(String mrn, Long labOrderId, LabResult labResult);

    /**
     * Correct a lab result.
     * Creates a correction instead of overwriting the previous result.
     * Correction reason is required.
     * Result status becomes CORRECTED.
     * Original result history remains traceable.
     *
     * @param mrn the patient's MRN
     * @param labOrderId the lab order ID
     * @param correctedResult the corrected result data
     * @param correctionReason the reason for correction
     * @return the corrected lab result
     * @throws IllegalArgumentException if patient, lab order, or result not found, or correction reason missing
     */
    LabResult correctLabResult(String mrn, Long labOrderId, LabResult correctedResult, String correctionReason);

    /**
     * Get the result for a lab order.
     *
     * @param labOrderId the lab order ID
     * @return Optional containing the lab result if found
     */
    Optional<LabResult> getLabResult(Long labOrderId);

    /**
     * Check if a lab order has a result.
     *
     * @param labOrderId the lab order ID
     * @return true if result exists, false otherwise
     */
    boolean hasResult(Long labOrderId);

    /**
     * Validate that a lab order belongs to the specified patient.
     *
     * @param mrn the patient's MRN
     * @param labOrderId the lab order ID
     * @throws IllegalArgumentException if lab order does not belong to patient
     */
    void validateLabOrderBelongsToPatient(String mrn, Long labOrderId);
}
