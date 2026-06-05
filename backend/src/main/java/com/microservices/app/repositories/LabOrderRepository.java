package com.microservices.app.repositories;

import com.microservices.app.models.LabOrder;
import com.microservices.app.models.OrderPriority;
import com.microservices.app.models.Patient;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface LabOrderRepository extends JpaRepository<LabOrder, Long> {
    
    List<LabOrder> findByPatient(Patient patient);
    
    List<LabOrder> findByPatientAndPriority(Patient patient, OrderPriority priority);
    
    @Query("SELECT lo FROM LabOrder lo WHERE lo.patient = :patient AND lo.result IS NULL")
    List<LabOrder> findPendingByPatient(Patient patient);
}
