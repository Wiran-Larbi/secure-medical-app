package com.microservices.app.repositories;

import com.microservices.app.models.AppRole;
import com.microservices.app.models.Role;
import com.microservices.app.models.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class UserRepositoryTest extends RepositoryTestContainerBase {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Test
    void findUserByUserNameReturnsMatchingUser() {
        Role role = roleRepository.save(new Role(AppRole.ROLE_USER));
        User user = user("alice", "alice@example.com", role);
        userRepository.saveAndFlush(user);

        assertThat(userRepository.findUserByUserName("alice"))
                .isPresent()
                .get()
                .extracting(User::getEmail)
                .isEqualTo("alice@example.com");
    }

    @Test
    void findUserByEmailReturnsMatchingUser() {
        Role role = roleRepository.save(new Role(AppRole.ROLE_ADMIN));
        userRepository.saveAndFlush(user("admin", "admin@example.com", role));

        assertThat(userRepository.findUserByEmail("admin@example.com"))
                .isPresent()
                .get()
                .extracting(User::getUserName)
                .isEqualTo("admin");
    }

    @Test
    void existenceQueriesReflectPersistedUsers() {
        Role role = roleRepository.save(new Role(AppRole.ROLE_USER));
        userRepository.saveAndFlush(user("alice", "alice@example.com", role));

        assertThat(userRepository.existsByUserName("alice")).isTrue();
        assertThat(userRepository.existsByUserName("missing")).isFalse();
        assertThat(userRepository.existsByEmail("alice@example.com")).isTrue();
        assertThat(userRepository.existsByEmail("missing@example.com")).isFalse();
    }

    private static User user(String username, String email, Role role) {
        User user = new User(username, email, "encoded-password");
        user.setRole(role);
        user.setAccountNonLocked(true);
        user.setAccountNonExpired(true);
        user.setCredentialsNonExpired(true);
        user.setEnabled(true);
        user.setCredentialsExpiryDate(LocalDate.now().plusYears(1));
        user.setAccountExpiryDate(LocalDate.now().plusYears(1));
        user.setTwoFactorEnabled(false);
        user.setSignUpMethod("email");
        return user;
    }
}
