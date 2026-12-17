package com.innovation.lombokprg.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.innovation.lombokprg.dto.BottleneckDto;
import com.innovation.lombokprg.dto.BottleneckPredictionRequest;
import com.innovation.lombokprg.service.BottleneckService;

@RestController
@RequestMapping("/api/bottleneck")
@CrossOrigin(origins = {
        "http://localhost:3000",
        "http://localhost:3001",
        "http://localhost:5173"
})
public class BottleneckController {

    private final BottleneckService bottleneckService;

    public BottleneckController(BottleneckService bottleneckService) {
        this.bottleneckService = bottleneckService;
    }

    /**
     * Predict bottleneck risk using the selected facility's
     * saved operational data for the selected healthcare service.
     *
     * The ASHA request contains navigation context only.
     * Operational indicators must be loaded by the backend.
     */
    @PostMapping("/predict")
    @PreAuthorize("hasAnyRole('ADMIN', 'ASHA')")
    public ResponseEntity<BottleneckDto> predict(
            @RequestBody BottleneckPredictionRequest request) {

        BottleneckDto result = bottleneckService.predict(request);

        return ResponseEntity.ok(result);
    }

    /**
     * Get the model metrics.
     */
    @GetMapping("/metrics")
    @PreAuthorize("hasAnyRole('ADMIN', 'ASHA')")
    public ResponseEntity<Map<String, Object>> getMetrics() {

        return ResponseEntity.ok(
                bottleneckService.getModelMetrics()
        );
    }

    /**
     * Get feature-importance information.
     */
    @GetMapping("/features")
    @PreAuthorize("hasAnyRole('ADMIN', 'ASHA')")
    public ResponseEntity<Map<String, Object>> getFeatures() {

        return ResponseEntity.ok(
                bottleneckService.getFeatureImportance()
        );
    }

    /**
     * Get service-specific status records for facilities.
     */
    @GetMapping("/facilities")
    @PreAuthorize("hasAnyRole('ADMIN', 'ASHA')")
    public ResponseEntity<List<BottleneckDto>> getFacilityStatuses() {

        return ResponseEntity.ok(
                bottleneckService.getFacilityStatuses()
        );
    }
}