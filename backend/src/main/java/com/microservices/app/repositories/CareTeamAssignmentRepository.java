package com.microservices.app.repositories;

import com.microservices.app.models.CareTeamAssignment;
import com.microservices.app.models.CareTeamStatus;
import com.microservices.app.models.Clinician;
import com.microservices.app.models.Patient;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CareTeamAssignmentRepository extends JpaRepository<CareTeamAssignment, Long> {
    List<CareTeamAssignment> findByPatient(Patient patient);

    List<CareTeamAssignment> findByClinician(Clinician clinician);

    boolean existsByPatientAndClinicianAndStatus(Patient patient, Clinician clinician, CareTeamStatus status);
}
