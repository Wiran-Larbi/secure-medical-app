package com.microservices.app.repositories;

import com.microservices.app.models.AppRole;
import com.microservices.app.models.Role;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static org.assertj.core.api.Assertions.assertThat;

class RoleRepositoryTest extends RepositoryTestContainerBase {

    @Autowired
    private RoleRepository roleRepository;

    @Test
    void findRoleByRoleNameReturnsMatchingRole() {
        roleRepository.saveAndFlush(new Role(AppRole.ROLE_ADMIN));

        assertThat(roleRepository.findRoleByRoleName(AppRole.ROLE_ADMIN))
                .isPresent()
                .get()
                .extracting(Role::getRoleName)
                .isEqualTo(AppRole.ROLE_ADMIN);
    }

    @Test
    void findRoleByRoleNameReturnsEmptyForMissingRole() {
        assertThat(roleRepository.findRoleByRoleName(AppRole.ROLE_USER)).isEmpty();
    }
}
