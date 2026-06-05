package com.microservices.app.repositories;

import com.microservices.app.models.Consent;
import com.microservices.app.models.ConsentType;
import com.microservices.app.models.Patient;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ConsentRepository extends JpaRepository<Consent, Long> {
    List<Consent> findByPatient(Patient patient);

    List<Consent> findByPatientAndType(Patient patient, ConsentType type);
}
