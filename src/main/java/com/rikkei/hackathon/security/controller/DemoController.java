package com.rikkei.hackathon.security.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class DemoController {

    @GetMapping("/public/hello")
    public ResponseEntity<Map<String, String>> publicHello() {
        return ResponseEntity.ok(
                Map.of("message", "Public endpoint is working")
        );
    }

    @GetMapping("/user/profile")
    public ResponseEntity<Map<String, String>> userProfile() {
        return ResponseEntity.ok(
                Map.of("message", "User profile endpoint")
        );
    }

    @GetMapping("/admin/dashboard")
    public ResponseEntity<Map<String, String>> adminDashboard() {
        return ResponseEntity.ok(
                Map.of("message", "Admin dashboard endpoint")
        );
    }
}