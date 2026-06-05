package com.microservices.app.repositories;

import com.microservices.app.models.Clinician;
import com.microservices.app.models.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ClinicianRepository extends JpaRepository<Clinician, Long> {
    Optional<Clinician> findByLicenseNumber(String licenseNumber);

    Optional<Clinician> findByUser(User user);

    boolean existsByLicenseNumber(String licenseNumber);
}
