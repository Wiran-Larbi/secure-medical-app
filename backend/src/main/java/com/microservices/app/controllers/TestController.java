package com.microservices.app.controllers;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class TestController {
    
    @GetMapping("/api/test")
    public String test() {
        System.out.println("=== TEST CONTROLLER REACHED ===");
        return "It works!";
    }

    @GetMapping("/")
    public String healthCheck() {
        return "OK";
    }
}
