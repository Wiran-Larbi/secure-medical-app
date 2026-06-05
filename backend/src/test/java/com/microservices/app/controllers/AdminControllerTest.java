package com.microservices.app.controllers;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.microservices.app.dtos.UserDTO;
import com.microservices.app.logging.SecurityAuditLogger;
import com.microservices.app.models.AppRole;
import com.microservices.app.models.Role;
import com.microservices.app.models.User;
import com.microservices.app.security.RateLimitInterceptor;
import com.microservices.app.security.request.UpdateAccountStatusRequest;
import com.microservices.app.security.request.UpdatePasswordRequest;
import com.microservices.app.security.request.UpdateRoleRequest;
import com.microservices.app.security.WebConfig;
import com.microservices.app.services.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(
        value = AdminController.class,
        excludeFilters = @ComponentScan.Filter(
                type = FilterType.ASSIGNABLE_TYPE,
                classes = {WebConfig.class, RateLimitInterceptor.class}
        )
)
@AutoConfigureMockMvc(addFilters = false)
class AdminControllerTest {

    @Autowired
    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @MockitoBean
    private SecurityAuditLogger auditLogger;

    @MockitoBean
    private UserService userService;

    @Test
    void getAllUsersReturnsUsersFromService() throws Exception {
        when(userService.getAllUsers()).thenReturn(List.of(new User("alice", "alice@example.com", "encoded")));

        mockMvc.perform(get("/api/admin/users/get").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].userName").value("alice"))
                .andExpect(jsonPath("$[0].email").value("alice@example.com"));
    }

    @Test
    void updateUserRoleDelegatesToService() throws Exception {
        UpdateRoleRequest request = new UpdateRoleRequest(10L, "ROLE_ADMIN");

        mockMvc.perform(put("/api/admin/role/update")
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(content().string("User role updated"));

        verify(userService).updateUserRole(10L, "ROLE_ADMIN");
    }

    @Test
    void getUserReturnsUserDtoFromService() throws Exception {
        Role role = new Role(AppRole.ROLE_USER);
        UserDTO dto = new UserDTO(
                10L,
                "alice",
                "alice@example.com",
                true,
                true,
                true,
                true,
                LocalDate.now().plusYears(1),
                LocalDate.now().plusYears(1),
                "SECRET",
                false,
                "email",
                role,
                null,
                null
        );
        when(userService.getUserById(10L)).thenReturn(dto);

        mockMvc.perform(get("/api/admin/user/10").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(10))
                .andExpect(jsonPath("$.userName").value("alice"));
    }

    @Test
    void updateLockStatusDelegatesToService() throws Exception {
        UpdateAccountStatusRequest request = new UpdateAccountStatusRequest(10L, true);

        mockMvc.perform(put("/api/admin/update-lock-status")
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(content().string("Account lock status updated"));

        verify(userService).updateAccountLockStatus(10L, true);
    }

    @Test
    void updatePasswordReturnsBadRequestWhenServiceRejectsPassword() throws Exception {
        UpdatePasswordRequest request = new UpdatePasswordRequest(10L, "Password1@");
        doThrow(new RuntimeException("Failed to update password"))
                .when(userService).updatePassword(10L, "Password1@");

        mockMvc.perform(put("/api/admin/update-password")
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(content().string("Failed to update password"));
    }
}
