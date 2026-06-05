package com.microservices.app.repositories;

import com.microservices.app.models.AppRole;
import com.microservices.app.models.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RoleRepository extends JpaRepository<Role, Long> {
    Optional<Role> findRoleByRoleName(AppRole roleName);
    List<Role> findAll();
}
