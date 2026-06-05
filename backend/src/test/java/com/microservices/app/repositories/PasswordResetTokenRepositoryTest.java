package com.microservices.app.repositories;

import com.microservices.app.models.AppRole;
import com.microservices.app.models.PasswordResetToken;
import com.microservices.app.models.Role;
import com.microservices.app.models.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class PasswordResetTokenRepositoryTest extends RepositoryTestContainerBase {

    @Autowired
    private PasswordResetTokenRepository passwordResetTokenRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private UserRepository userRepository;

    @Test
    void findByTokenReturnsMatchingToken() {
        Role role = roleRepository.save(new Role(AppRole.ROLE_USER));
        User user = new User("alice", "alice@example.com", "encoded-password");
        user.setRole(role);
        userRepository.saveAndFlush(user);
        PasswordResetToken token = new PasswordResetToken("token-123", Instant.now().plusSeconds(3600), user);
        passwordResetTokenRepository.saveAndFlush(token);

        assertThat(passwordResetTokenRepository.findByToken("token-123"))
                .isPresent()
                .get()
                .extracting(PasswordResetToken::getUser)
                .extracting(User::getUserName)
                .isEqualTo("alice");
    }

    @Test
    void findByTokenReturnsEmptyForMissingToken() {
        assertThat(passwordResetTokenRepository.findByToken("missing")).isEmpty();
    }
}
