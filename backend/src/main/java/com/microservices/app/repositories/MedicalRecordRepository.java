package com.microservices.app.repositories;

import com.microservices.app.models.MedicalRecord;
import com.microservices.app.models.Patient;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface MedicalRecordRepository extends JpaRepository<MedicalRecord, Long> {
    Optional<MedicalRecord> findByMrn(String mrn);

    Optional<MedicalRecord> findByPatient(Patient patient);
}
