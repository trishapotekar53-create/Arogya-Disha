package com.innovation.lombokprg.service;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import com.innovation.lombokprg.model.HospitalResource;

@Service
public class AiPredictionClient {

    private final RestClient restClient;

    public AiPredictionClient(
            @Value("${ai.service.url:http://localhost:8000}") String aiServiceUrl) {

        this.restClient = RestClient.builder()
                .baseUrl(aiServiceUrl)
                .build();
    }

    public Map<String, Object> predict(HospitalResource resource) {

        Map<String, Object> request = new LinkedHashMap<>();

        request.put("patient_demand", resource.getPatientDemand());
        request.put("staff_workload", resource.getStaffWorkload());
        request.put("medicine_stock", resource.getMedicineStock());
        request.put("diagnostic_availability", resource.getDiagnosticAvailability());
        request.put("equipment_availability", resource.getEquipmentAvailability());
        request.put("equipment_downtime", resource.getEquipmentDowntime());
        request.put("service_capacity", resource.getServiceCapacity());

        Map<String, Object> response = restClient.post()
                .uri("/predict")
                .contentType(MediaType.APPLICATION_JSON)
                .body(request)
                .retrieve()
                .body(Map.class);

        return response;
    }
}