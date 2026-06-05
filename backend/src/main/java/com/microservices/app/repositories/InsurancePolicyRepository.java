package com.microservices.app.repositories;

import com.microservices.app.models.InsurancePolicy;
import com.microservices.app.models.Patient;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface InsurancePolicyRepository extends JpaRepository<InsurancePolicy, Long> {
    
    List<InsurancePolicy> findByPatient(Patient patient);
    
    Optional<InsurancePolicy> findByPatientAndIsPrimary(Patient patient, boolean isPrimary);
    
    List<InsurancePolicy> findByPatientAndIsPrimaryTrue(Patient patient);
}
