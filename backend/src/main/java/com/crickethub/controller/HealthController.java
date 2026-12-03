package com.crickethub.controller;

import com.crickethub.dto.ApiResponse;
import com.crickethub.util.AppConstants;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/health")
public class HealthController {

    @GetMapping
    public ResponseEntity<ApiResponse<Map<String, String>>> getHealth() {
        Map<String, String> payload = Map.of(
            "status", "UP",
            "service", AppConstants.APP_NAME,
            "version", AppConstants.API_VERSION
        );
        return ResponseEntity.ok(ApiResponse.ok("CricketHub backend is healthy", payload));
    }
}
