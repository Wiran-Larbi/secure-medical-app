package com.microservices.app.services.impl;

import com.microservices.app.logging.SecurityAuditLogger;
import com.microservices.app.models.Clinician;
import com.microservices.app.models.LabOrder;
import com.microservices.app.models.LabResult;
import com.microservices.app.models.MedicalRecord;
import com.microservices.app.models.OrderPriority;
import com.microservices.app.models.Patient;
import com.microservices.app.models.ResultStatus;
import com.microservices.app.repositories.LabOrderRepository;
import com.microservices.app.repositories.LabResultRepository;
import com.microservices.app.repositories.MedicalRecordRepository;
import com.microservices.app.repositories.PatientRepository;
import com.microservices.app.services.CareTeamService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class LabOrderServiceImplTest {

    @Mock
    private LabOrderRepository labOrderRepository;

    @Mock
    private LabResultRepository labResultRepository;

    @Mock
    private PatientRepository patientRepository;

    @Mock
    private MedicalRecordRepository medicalRecordRepository;

    @Mock
    private CareTeamService careTeamService;

    @Mock
    private SecurityAuditLogger auditLogger;

    @InjectMocks
    private LabOrderServiceImpl labOrderService;

    private Patient patient;
    private MedicalRecord medicalRecord;
    private LabOrder labOrder;
    private Clinician clinician;
    private final String mrn = "MRN12345";
    private final Long orderId = 1L;

    @BeforeEach
    void setUp() {
        patient = new Patient();
        patient.setPatientId(10L);
        patient.setMrn(mrn);

        medicalRecord = new MedicalRecord();
        medicalRecord.setPatient(patient);
        medicalRecord.setArchived(false);

        clinician = new Clinician();
        clinician.setClinicianId(1L);

        labOrder = new LabOrder();
        labOrder.setId(orderId);
        labOrder.setPatient(patient);
        labOrder.setTestName("Blood Test");
        labOrder.setClinicalReason("Routine checkup");
        labOrder.setClinician(clinician);
    }

    @Test
    void placeLabOrder_Success() {
        when(patientRepository.findByMrn(mrn)).thenReturn(Optional.of(patient));
        when(medicalRecordRepository.findByPatient(patient)).thenReturn(Optional.of(medicalRecord));
        when(labOrderRepository.save(any(LabOrder.class))).thenReturn(labOrder);

        LabOrder result = labOrderService.placeLabOrder(mrn, labOrder);

        assertNotNull(result);
        assertEquals(orderId, result.getId());
        assertEquals(OrderPriority.ROUTINE, result.getPriority());
        verify(careTeamService).validateClinicianAccess(mrn, 1L);
        verify(medicalRecordRepository).save(medicalRecord);
        verify(auditLogger).logLabOrderPlaced(eq(mrn), eq(orderId), eq(1L), eq("Blood Test"));
    }

    @Test
    void placeLabOrder_ArchivedMedicalRecord() {
        medicalRecord.setArchived(true);
        when(patientRepository.findByMrn(mrn)).thenReturn(Optional.of(patient));
        when(medicalRecordRepository.findByPatient(patient)).thenReturn(Optional.of(medicalRecord));

        assertThrows(IllegalStateException.class, () -> labOrderService.placeLabOrder(mrn, labOrder));
    }

    @Test
    void listLabOrders_Success() {
        when(patientRepository.findByMrn(mrn)).thenReturn(Optional.of(patient));
        when(labOrderRepository.findByPatient(patient)).thenReturn(Collections.singletonList(labOrder));

        List<LabOrder> results = labOrderService.listLabOrders(mrn);

        assertEquals(1, results.size());
        verify(labOrderRepository).findByPatient(patient);
    }

    @Test
    void listLabOrdersByPriority_Success() {
        when(patientRepository.findByMrn(mrn)).thenReturn(Optional.of(patient));
        when(labOrderRepository.findByPatientAndPriority(patient, OrderPriority.URGENT)).thenReturn(Collections.singletonList(labOrder));

        List<LabOrder> results = labOrderService.listLabOrdersByPriority(mrn, OrderPriority.URGENT);

        assertEquals(1, results.size());
        verify(labOrderRepository).findByPatientAndPriority(patient, OrderPriority.URGENT);
    }

    @Test
    void listPendingLabOrders_Success() {
        when(patientRepository.findByMrn(mrn)).thenReturn(Optional.of(patient));
        when(labOrderRepository.findPendingByPatient(patient)).thenReturn(Collections.singletonList(labOrder));

        List<LabOrder> results = labOrderService.listPendingLabOrders(mrn);

        assertEquals(1, results.size());
        verify(labOrderRepository).findPendingByPatient(patient);
    }

    @Test
    void getLabOrderById_Success() {
        when(patientRepository.findByMrn(mrn)).thenReturn(Optional.of(patient));
        when(labOrderRepository.findById(orderId)).thenReturn(Optional.of(labOrder));

        Optional<LabOrder> result = labOrderService.getLabOrderById(mrn, orderId);

        assertTrue(result.isPresent());
        assertEquals(orderId, result.get().getId());
    }

    @Test
    void recordLabResult_Success() {
        LabResult labResult = new LabResult();
        labResult.setResultValue("Normal");

        when(patientRepository.findByMrn(mrn)).thenReturn(Optional.of(patient));
        when(medicalRecordRepository.findByPatient(patient)).thenReturn(Optional.of(medicalRecord));
        when(labOrderRepository.findById(orderId)).thenReturn(Optional.of(labOrder));
        when(labResultRepository.existsByLabOrder(labOrder)).thenReturn(false);

        LabResult savedResult = new LabResult();
        savedResult.setId(100L);
        savedResult.setStatus(ResultStatus.PRELIMINARY);
        when(labResultRepository.save(any(LabResult.class))).thenReturn(savedResult);

        LabResult result = labOrderService.recordLabResult(mrn, orderId, labResult);

        assertNotNull(result);
        assertEquals(100L, result.getId());
        verify(medicalRecordRepository).save(medicalRecord);
        verify(auditLogger).logLabResultRecorded(mrn, orderId, 100L);
    }

    @Test
    void recordLabResult_AlreadyHasResult() {
        LabResult labResult = new LabResult();
        when(patientRepository.findByMrn(mrn)).thenReturn(Optional.of(patient));
        when(medicalRecordRepository.findByPatient(patient)).thenReturn(Optional.of(medicalRecord));
        when(labOrderRepository.findById(orderId)).thenReturn(Optional.of(labOrder));
        when(labResultRepository.existsByLabOrder(labOrder)).thenReturn(true);

        assertThrows(IllegalArgumentException.class, () -> labOrderService.recordLabResult(mrn, orderId, labResult));
    }

    @Test
    void correctLabResult_Success() {
        LabResult existingResult = new LabResult();
        existingResult.setId(100L);
        existingResult.setStatus(ResultStatus.FINAL);

        LabResult correctedResult = new LabResult();
        correctedResult.setResultValue("Abnormal");

        when(patientRepository.findByMrn(mrn)).thenReturn(Optional.of(patient));
        when(labOrderRepository.findById(orderId)).thenReturn(Optional.of(labOrder));
        when(labResultRepository.findByLabOrder(labOrder)).thenReturn(Optional.of(existingResult));
        when(labResultRepository.save(any(LabResult.class))).thenReturn(existingResult);
        when(medicalRecordRepository.findByPatient(patient)).thenReturn(Optional.of(medicalRecord));

        LabResult result = labOrderService.correctLabResult(mrn, orderId, correctedResult, "Typo");

        assertNotNull(result);
        assertEquals(ResultStatus.CORRECTED, result.getStatus());
        assertEquals("Typo", result.getCorrectionReason());
        assertEquals("Abnormal", result.getResultValue());
        verify(medicalRecordRepository).save(medicalRecord);
        verify(auditLogger).logLabResultCorrected(mrn, orderId, 100L, "Typo");
    }

    @Test
    void getLabResult_Success() {
        LabResult labResult = new LabResult();
        when(labOrderRepository.findById(orderId)).thenReturn(Optional.of(labOrder));
        when(labResultRepository.findByLabOrder(labOrder)).thenReturn(Optional.of(labResult));

        Optional<LabResult> result = labOrderService.getLabResult(orderId);

        assertTrue(result.isPresent());
    }

    @Test
    void hasResult_Success() {
        when(labOrderRepository.findById(orderId)).thenReturn(Optional.of(labOrder));
        when(labResultRepository.existsByLabOrder(labOrder)).thenReturn(true);

        assertTrue(labOrderService.hasResult(orderId));
    }

    @Test
    void validateLabOrderBelongsToPatient_WrongPatient() {
        Patient wrongPatient = new Patient();
        wrongPatient.setPatientId(99L);
        when(patientRepository.findByMrn(mrn)).thenReturn(Optional.of(wrongPatient));
        when(labOrderRepository.findById(orderId)).thenReturn(Optional.of(labOrder));

        assertThrows(IllegalArgumentException.class, () -> labOrderService.validateLabOrderBelongsToPatient(mrn, orderId));
    }
}
