package com.microservices.app.repositories;

import com.microservices.app.models.LabOrder;
import com.microservices.app.models.LabResult;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface LabResultRepository extends JpaRepository<LabResult, Long> {
    
    Optional<LabResult> findByLabOrder(LabOrder labOrder);
    
    boolean existsByLabOrder(LabOrder labOrder);
}
