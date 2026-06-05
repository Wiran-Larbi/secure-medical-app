package com.microservices.app.controllers;

import com.microservices.app.security.RateLimitInterceptor;
import com.microservices.app.security.WebConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.csrf.DefaultCsrfToken;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(
        value = CsrfController.class,
        excludeFilters = @ComponentScan.Filter(
                type = FilterType.ASSIGNABLE_TYPE,
                classes = {WebConfig.class, RateLimitInterceptor.class}
        )
)
@AutoConfigureMockMvc(addFilters = false)
class CsrfControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void csrfTokenReturnsErrorWhenTokenIsUnavailable() throws Exception {
        mockMvc.perform(get("/api/csrf-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.error").value("CSRF token not available"));
    }

    @Test
    void csrfTokenReturnsTokenDetailsWhenTokenIsAvailable() throws Exception {
        CsrfToken csrfToken = new DefaultCsrfToken("X-CSRF-TOKEN", "_csrf", "token-123");

        mockMvc.perform(get("/api/csrf-token")
                        .requestAttr(CsrfToken.class.getName(), csrfToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("token-123"))
                .andExpect(jsonPath("$.headerName").value("X-CSRF-TOKEN"))
                .andExpect(jsonPath("$.parameterName").value("_csrf"));
    }
}
