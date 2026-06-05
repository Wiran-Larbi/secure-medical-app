package com.microservices.app.services.impl;

import com.microservices.app.logging.SecurityAuditLogger;
import com.microservices.app.models.EmergencyContact;
import com.microservices.app.models.InsurancePolicy;
import com.microservices.app.models.MedicalRecord;
import com.microservices.app.models.Patient;
import com.microservices.app.repositories.EmergencyContactRepository;
import com.microservices.app.repositories.InsurancePolicyRepository;
import com.microservices.app.repositories.MedicalRecordRepository;
import com.microservices.app.repositories.PatientRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class PatientServiceImplTest {

    @Mock
    private PatientRepository patientRepository;

    @Mock
    private EmergencyContactRepository emergencyContactRepository;

    @Mock
    private InsurancePolicyRepository insurancePolicyRepository;

    @Mock
    private MedicalRecordRepository medicalRecordRepository;

    @Mock
    private SecurityAuditLogger auditLogger;

    @InjectMocks
    private PatientServiceImpl patientService;

    @Test
    void testRegisterPatient_Success() {
        Patient patient = new Patient();
        patient.setMrn("MRN123");

        EmergencyContact contact = new EmergencyContact();
        contact.setName("John Doe");

        List<EmergencyContact> contacts = Collections.singletonList(contact);

        when(patientRepository.existsByMrn("MRN123")).thenReturn(false);
        when(patientRepository.save(patient)).thenReturn(patient);

        Patient registeredPatient = patientService.registerPatient(patient, contacts);

        assertNotNull(registeredPatient);
        verify(medicalRecordRepository, times(1)).save(any(MedicalRecord.class));
        verify(emergencyContactRepository, times(1)).save(any(EmergencyContact.class));
        verify(auditLogger, times(1)).logPatientRegistered("MRN123");
    }

    @Test
    void testRegisterPatient_DuplicateMrn() {
        Patient patient = new Patient();
        patient.setMrn("MRN123");

        when(patientRepository.existsByMrn("MRN123")).thenReturn(true);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            patientService.registerPatient(patient, new ArrayList<>());
        });

        assertEquals("Patient with MRN already exists: MRN123", exception.getMessage());
    }

    @Test
    void testGetPatientByMrn() {
        Patient patient = new Patient();
        patient.setMrn("MRN123");

        when(patientRepository.findByMrn("MRN123")).thenReturn(Optional.of(patient));

        Optional<Patient> foundPatient = patientService.getPatientByMrn("MRN123");

        assertTrue(foundPatient.isPresent());
        assertEquals("MRN123", foundPatient.get().getMrn());
    }

    @Test
    void testGetPatientById() {
        Patient patient = new Patient();
        patient.setPatientId(1L);

        when(patientRepository.findById(1L)).thenReturn(Optional.of(patient));

        Optional<Patient> foundPatient = patientService.getPatientById(1L);

        assertTrue(foundPatient.isPresent());
        assertEquals(1L, foundPatient.get().getPatientId());
    }

    @Test
    void testUpdatePatientDemographics() {
        Patient existingPatient = new Patient();
        existingPatient.setMrn("MRN123");
        existingPatient.setFirstName("OldName");

        Patient updatedPatient = new Patient();
        updatedPatient.setFirstName("NewName");

        when(patientRepository.findByMrn("MRN123")).thenReturn(Optional.of(existingPatient));
        when(patientRepository.save(existingPatient)).thenReturn(existingPatient);

        Patient savedPatient = patientService.updatePatientDemographics("MRN123", updatedPatient);

        assertEquals("NewName", savedPatient.getFirstName());
        verify(auditLogger, times(1)).logPatientDemographicsUpdated("MRN123");
    }

    @Test
    void testAddEmergencyContact() {
        Patient patient = new Patient();
        patient.setMrn("MRN123");

        EmergencyContact contact = new EmergencyContact();
        contact.setName("Jane Doe");
        contact.setRelationship("Sister");
        contact.setPhone("1234567890");

        when(patientRepository.findByMrn("MRN123")).thenReturn(Optional.of(patient));
        when(emergencyContactRepository.save(contact)).thenReturn(contact);

        EmergencyContact savedContact = patientService.addEmergencyContact("MRN123", contact);

        assertNotNull(savedContact);
        assertEquals(patient, savedContact.getPatient());
        verify(emergencyContactRepository, times(1)).save(contact);
    }

    @Test
    void testUpdateEmergencyContact() {
        Patient patient = new Patient();
        patient.setPatientId(1L);
        patient.setMrn("MRN123");

        EmergencyContact existingContact = new EmergencyContact();
        existingContact.setPatient(patient);

        EmergencyContact updatedContact = new EmergencyContact();
        updatedContact.setName("Updated Name");
        updatedContact.setRelationship("Updated Rel");
        updatedContact.setPhone("9876543210");

        when(patientRepository.findByMrn("MRN123")).thenReturn(Optional.of(patient));
        when(emergencyContactRepository.findById(1L)).thenReturn(Optional.of(existingContact));
        when(emergencyContactRepository.save(existingContact)).thenReturn(existingContact);

        EmergencyContact savedContact = patientService.updateEmergencyContact("MRN123", 1L, updatedContact);

        assertEquals("Updated Name", savedContact.getName());
        verify(emergencyContactRepository, times(1)).save(existingContact);
    }

    @Test
    void testDeleteEmergencyContact() {
        Patient patient = new Patient();
        patient.setPatientId(1L);
        patient.setMrn("MRN123");

        EmergencyContact contact1 = new EmergencyContact();
        contact1.setPatient(patient);
        EmergencyContact contact2 = new EmergencyContact();
        contact2.setPatient(patient);

        List<EmergencyContact> contacts = new ArrayList<>();
        contacts.add(contact1);
        contacts.add(contact2);
        patient.setEmergencyContacts(contacts);

        when(patientRepository.findByMrn("MRN123")).thenReturn(Optional.of(patient));
        when(emergencyContactRepository.findById(1L)).thenReturn(Optional.of(contact1));

        patientService.deleteEmergencyContact("MRN123", 1L);

        verify(emergencyContactRepository, times(1)).delete(contact1);
    }

    @Test
    void testDeleteEmergencyContactLastOneThrowsException() {
        Patient patient = new Patient();
        patient.setPatientId(1L);
        patient.setMrn("MRN123");

        EmergencyContact contact = new EmergencyContact();
        contact.setPatient(patient);

        List<EmergencyContact> contacts = new ArrayList<>();
        contacts.add(contact);
        patient.setEmergencyContacts(contacts);

        when(patientRepository.findByMrn("MRN123")).thenReturn(Optional.of(patient));
        when(emergencyContactRepository.findById(1L)).thenReturn(Optional.of(contact));

        assertThrows(IllegalArgumentException.class, () -> patientService.deleteEmergencyContact("MRN123", 1L));
    }

    @Test
    void testAddInsurancePolicy() {
        Patient patient = new Patient();
        patient.setMrn("MRN123");

        InsurancePolicy policy = new InsurancePolicy();
        policy.setPolicyNumber("POL123");
        policy.setPrimary(true);

        when(patientRepository.findByMrn("MRN123")).thenReturn(Optional.of(patient));
        when(insurancePolicyRepository.save(policy)).thenReturn(policy);

        InsurancePolicy savedPolicy = patientService.addInsurancePolicy("MRN123", policy);

        assertNotNull(savedPolicy);
        verify(insurancePolicyRepository, times(1)).save(policy);
    }
}
