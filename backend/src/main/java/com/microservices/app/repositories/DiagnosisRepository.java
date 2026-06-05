package com.microservices.app.repositories;

import com.microservices.app.models.Diagnosis;
import com.microservices.app.models.Patient;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DiagnosisRepository extends JpaRepository<Diagnosis, Long> {
    
    List<Diagnosis> findByPatient(Patient patient);
    
    List<Diagnosis> findByPatientAndActive(Patient patient, boolean active);
}
