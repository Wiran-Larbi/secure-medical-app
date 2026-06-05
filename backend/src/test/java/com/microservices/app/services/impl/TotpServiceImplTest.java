package com.microservices.app.services.impl;

import com.warrenstrange.googleauth.GoogleAuthenticator;
import com.warrenstrange.googleauth.GoogleAuthenticatorKey;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TotpServiceImplTest {

    @Test
    void generateSecretDelegatesToGoogleAuthenticator() {
        GoogleAuthenticator googleAuthenticator = mock(GoogleAuthenticator.class);
        GoogleAuthenticatorKey key = mock(GoogleAuthenticatorKey.class);
        when(googleAuthenticator.createCredentials()).thenReturn(key);

        TotpServiceImpl totpService = new TotpServiceImpl(googleAuthenticator);

        assertThat(totpService.generateSecret()).isSameAs(key);
        verify(googleAuthenticator).createCredentials();
    }

    @Test
    void verifyCodeDelegatesToGoogleAuthenticator() {
        GoogleAuthenticator googleAuthenticator = mock(GoogleAuthenticator.class);
        when(googleAuthenticator.authorize("SECRET", 123456)).thenReturn(true);

        TotpServiceImpl totpService = new TotpServiceImpl(googleAuthenticator);

        assertThat(totpService.verifyCode("SECRET", 123456)).isTrue();
        verify(googleAuthenticator).authorize("SECRET", 123456);
    }
}
