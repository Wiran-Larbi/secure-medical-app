package com.microservices.app.repositories;

import com.microservices.app.models.Patient;
import com.microservices.app.models.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PatientRepository extends JpaRepository<Patient, Long> {
    Optional<Patient> findByMrn(String mrn);

    Optional<Patient> findByUser(User user);

    boolean existsByMrn(String mrn);
}
