package com.microservices.app.security.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ApiDataRequest {
    
    @NotBlank(message = "Data key is required")
    @Size(max = 100, message = "Data key must not exceed 100 characters")
    private String key;
    
    @NotBlank(message = "Data value is required")
    @Size(max = 1000, message = "Data value must not exceed 1000 characters")
    private String value;
    
    // For additional flexible data
    private Map<String, Object> additionalData;
}
