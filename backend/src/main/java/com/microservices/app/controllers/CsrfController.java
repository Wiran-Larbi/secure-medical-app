package com.microservices.app.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

@RestController
@Tag(name = "CSRF", description = "CSRF token management for secure form submissions")
public class CsrfController {
    @Operation(
            summary = "Get CSRF token",
            description = "Retrieve CSRF token for secure form submissions. Token must be included in state-changing requests.",
            security = {}
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "CSRF token retrieved successfully",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = Map.class))
            )
    })
    @GetMapping("/api/csrf-token")
    public Map<String, String> csrfToken(
            @Parameter(hidden = true) CsrfToken csrfToken) {
        Map<String, String> response = new HashMap<>();
        
        if (csrfToken == null) {
            response.put("error", "CSRF token not available");
            return response;
        }
        
        response.put("token", csrfToken.getToken());
        response.put("headerName", csrfToken.getHeaderName());
        response.put("parameterName", csrfToken.getParameterName());
        
        return response;
    }
}
