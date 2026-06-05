package com.microservices.app.repositories;

import com.microservices.app.models.Patient;
import com.microservices.app.models.Prescription;
import com.microservices.app.models.PrescriptionStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PrescriptionRepository extends JpaRepository<Prescription, Long> {
    
    List<Prescription> findByPatient(Patient patient);
    
    List<Prescription> findByPatientAndStatus(Patient patient, PrescriptionStatus status);
    
    List<Prescription> findByRenewedFromPrescription(Prescription originalPrescription);
}
