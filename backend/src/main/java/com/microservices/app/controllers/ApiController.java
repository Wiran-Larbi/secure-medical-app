package com.microservices.app.controllers;

import com.microservices.app.security.request.ApiDataRequest;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/")
@Validated
public class ApiController {

    private static final Logger logger = LoggerFactory.getLogger(ApiController.class);

    @GetMapping("/api/hello")
    public ResponseEntity<Map<String, String>> hello(
            @RequestParam(defaultValue = "World") 
            @Size(max = 100, message = "Name must not exceed 100 characters") 
            String name,
            HttpServletRequest request) {
        String ip = request.getRemoteAddr();
        logger.info("Hello API called with name: {} from IP: {}", name, ip);
        
        try {
            Map<String, String> response = new HashMap<>();
            response.put("message", "Hello, " + name + "!");
            response.put("status", "success");
            logger.debug("Hello API response generated successfully for name: {}", name);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            logger.error("Failed to process hello API request: {}", e.getMessage(), e);
            throw e;
        }
    }

    @GetMapping("/help")
    public ResponseEntity<Map<String, String>> help(HttpServletRequest request) {
        String ip = request.getRemoteAddr();
        logger.info("Help API called from IP: {}", ip);
        
        try {
            Map<String, String> response = new HashMap<>();
            response.put("message", "Help, !");
            response.put("status", "success");
            logger.debug("Help API response generated successfully");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            logger.error("Failed to process help API request: {}", e.getMessage(), e);
            throw e;
        }
    }

    @PostMapping("/api/data")
    public ResponseEntity<Map<String, Object>> createData(@Valid @RequestBody ApiDataRequest request,
                                                           HttpServletRequest httpRequest) {
        String ip = httpRequest.getRemoteAddr();
        logger.info("API data request received with key: {} from IP: {}", request.getKey(), ip);
        
        try {
            Map<String, Object> response = new HashMap<>();
            response.put("key", request.getKey());
            response.put("value", request.getValue());
            response.put("additionalData", request.getAdditionalData());
            response.put("status", "created");
            response.put("timestamp", System.currentTimeMillis());
            
            logger.info("API data processed successfully for key: {}", request.getKey());
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            logger.error("Failed to process API data request for key {}: {}", request.getKey(), e.getMessage(), e);
            throw e;
        }
    }
}
