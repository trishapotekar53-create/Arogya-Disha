package com.innovation.lombokprg.controller;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.innovation.lombokprg.model.HospitalResource;
import com.innovation.lombokprg.repository.HospitalResourceRepository;
import com.innovation.lombokprg.service.AiPredictionClient;

@RestController
@RequestMapping("/api/ai")
public class AiTestController {

    private final HospitalResourceRepository resourceRepository;
    private final AiPredictionClient aiPredictionClient;

    public AiTestController(
            HospitalResourceRepository resourceRepository,
            AiPredictionClient aiPredictionClient) {

        this.resourceRepository = resourceRepository;
        this.aiPredictionClient = aiPredictionClient;
    }

    @GetMapping("/test")
    public ResponseEntity<?> testAiPrediction() {

        HospitalResource resource = resourceRepository.findAll()
                .stream()
                .findFirst()
                .orElse(null);

        if (resource == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "No hospital resource data found"));
        }

        try {
            Map<String, Object> prediction =
                    aiPredictionClient.predict(resource);

            return ResponseEntity.ok(prediction);

        } catch (Exception exception) {
            return ResponseEntity.internalServerError()
                    .body(Map.of(
                            "message", "AI service connection failed",
                            "error", exception.getMessage()
                    ));
        }
    }
}