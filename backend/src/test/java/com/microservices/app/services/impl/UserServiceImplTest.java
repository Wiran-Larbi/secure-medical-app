package com.microservices.app.services.impl;

import com.microservices.app.models.AppRole;
import com.microservices.app.models.PasswordResetToken;
import com.microservices.app.models.Role;
import com.microservices.app.models.User;
import com.microservices.app.repositories.PasswordResetTokenRepository;
import com.microservices.app.repositories.RoleRepository;
import com.microservices.app.repositories.UserRepository;
import com.microservices.app.services.TotpService;
import com.microservices.app.utils.EmailService;
import com.warrenstrange.googleauth.GoogleAuthenticatorKey;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceImplTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private RoleRepository roleRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private PasswordResetTokenRepository passwordResetTokenRepository;

    @Mock
    private EmailService emailService;

    @Mock
    private TotpService totpService;

    @InjectMocks
    private UserServiceImpl userService;

    @BeforeEach
    void setUp() {
        userService.frontendUrl = "https://frontend.test";
    }

    @Test
    void updateUserRoleAssignsRequestedRoleAndSavesUser() {
        User user = user("alice");
        Role adminRole = new Role(AppRole.ROLE_ADMIN);
        when(userRepository.findById(10L)).thenReturn(Optional.of(user));
        when(roleRepository.findRoleByRoleName(AppRole.ROLE_ADMIN)).thenReturn(Optional.of(adminRole));

        userService.updateUserRole(10L, "ROLE_ADMIN");

        assertThat(user.getRole()).isSameAs(adminRole);
        verify(userRepository).save(user);
    }

    @Test
    void updatePasswordEncodesPasswordBeforeSaving() {
        User user = user("alice");
        when(userRepository.findById(10L)).thenReturn(Optional.of(user));
        when(passwordEncoder.encode("new-password")).thenReturn("encoded-password");

        userService.updatePassword(10L, "new-password");

        assertThat(user.getPassword()).isEqualTo("encoded-password");
        verify(userRepository).save(user);
    }

    @Test
    void generatePasswordResetTokenPersistsTokenAndSendsEmail() {
        User user = user("alice");
        user.setEmail("alice@example.com");
        when(userRepository.findUserByEmail("alice@example.com")).thenReturn(Optional.of(user));

        userService.generatePasswordResetToken("alice@example.com");

        ArgumentCaptor<PasswordResetToken> tokenCaptor = ArgumentCaptor.forClass(PasswordResetToken.class);
        verify(passwordResetTokenRepository).save(tokenCaptor.capture());
        PasswordResetToken token = tokenCaptor.getValue();

        assertThat(token.getUser()).isSameAs(user);
        assertThat(token.getToken()).isNotBlank();
        assertThat(token.getExpiryDate()).isAfter(Instant.now().plus(Duration.ofDays(29)));
        verify(emailService).sendPasswordResetEmail(
                eq("alice@example.com"),
                eq("https://frontend.test/reset-password?token=" + token.getToken())
        );
    }

    @Test
    void resetPasswordEncodesPasswordAndMarksTokenAsUsed() {
        User user = user("alice");
        PasswordResetToken resetToken = new PasswordResetToken(
                "reset-token",
                Instant.now().plus(Duration.ofHours(1)),
                user
        );
        when(passwordResetTokenRepository.findByToken("reset-token")).thenReturn(Optional.of(resetToken));
        when(passwordEncoder.encode("new-password")).thenReturn("encoded-password");

        userService.resetPassword("reset-token", "new-password");

        assertThat(user.getPassword()).isEqualTo("encoded-password");
        assertThat(resetToken.isUsed()).isTrue();
        verify(userRepository).save(user);
        verify(passwordResetTokenRepository).save(resetToken);
    }

    @Test
    void resetPasswordRejectsUsedToken() {
        PasswordResetToken resetToken = new PasswordResetToken(
                "reset-token",
                Instant.now().plus(Duration.ofHours(1)),
                user("alice")
        );
        resetToken.setUsed(true);
        when(passwordResetTokenRepository.findByToken("reset-token")).thenReturn(Optional.of(resetToken));

        assertThatThrownBy(() -> userService.resetPassword("reset-token", "new-password"))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Password reset token is used");

        verifyNoInteractions(passwordEncoder);
    }

    @Test
    void resetPasswordRejectsExpiredToken() {
        PasswordResetToken resetToken = new PasswordResetToken(
                "reset-token",
                Instant.now().minus(Duration.ofMinutes(1)),
                user("alice")
        );
        when(passwordResetTokenRepository.findByToken("reset-token")).thenReturn(Optional.of(resetToken));

        assertThatThrownBy(() -> userService.resetPassword("reset-token", "new-password"))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Password reset token is expired");

        verifyNoInteractions(passwordEncoder);
    }

    @Test
    void generate2FASecretStoresGeneratedSecretOnUser() {
        User user = user("alice");
        GoogleAuthenticatorKey key = org.mockito.Mockito.mock(GoogleAuthenticatorKey.class);
        when(key.getKey()).thenReturn("SECRET");
        when(userRepository.findById(10L)).thenReturn(Optional.of(user));
        when(totpService.generateSecret()).thenReturn(key);

        GoogleAuthenticatorKey result = userService.generate2FASecret(10L);

        assertThat(result).isSameAs(key);
        assertThat(user.getTwoFactorSecret()).isEqualTo("SECRET");
        verify(userRepository).save(user);
    }

    @Test
    void validate2FACodeDelegatesToTotpServiceWithStoredSecret() {
        User user = user("alice");
        user.setTwoFactorSecret("SECRET");
        when(userRepository.findById(10L)).thenReturn(Optional.of(user));
        when(totpService.verifyCode("SECRET", 123456)).thenReturn(true);

        boolean valid = userService.validate2FACode(10L, 123456);

        assertThat(valid).isTrue();
    }

    @Test
    void disable2FATurnsFlagOff() {
        User user = user("alice");
        user.setTwoFactorEnabled(true);
        when(userRepository.findById(10L)).thenReturn(Optional.of(user));

        userService.disable2FA(10L);

        assertThat(user.isTwoFactorEnabled()).isFalse();
        verify(userRepository).save(user);
    }

    @Test
    void registerUserEncodesPasswordWhenPresent() {
        User user = user("alice");
        user.setPassword("raw-password");
        when(passwordEncoder.encode("raw-password")).thenReturn("encoded-password");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        User saved = userService.registerUser(user);

        assertThat(saved.getPassword()).isEqualTo("encoded-password");
        verify(userRepository).save(user);
    }

    private static User user(String username) {
        User user = new User(username, username + "@example.com", "password");
        user.setUserId(10L);
        return user;
    }
}
