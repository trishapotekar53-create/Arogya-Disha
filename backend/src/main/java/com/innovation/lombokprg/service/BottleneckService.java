package com.innovation.lombokprg.service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

import com.innovation.lombokprg.dto.BottleneckDto;
import com.innovation.lombokprg.dto.BottleneckPredictionRequest;
import com.innovation.lombokprg.model.FacilityServiceAvailability;
import com.innovation.lombokprg.model.Hospital;
import com.innovation.lombokprg.repository.FacilityServiceAvailabilityRepository;
import com.innovation.lombokprg.repository.HospitalRepository;

@Service
public class BottleneckService {

    private static final long MAX_DATA_AGE_HOURS = 24;

    private static final String DISCLAIMER =
            "Arogya Disha is a research prototype. Its model was trained "
            + "using synthetic training data and is not clinically validated. "
            + "Operational information is staff-reported and may be incomplete "
            + "or outdated. Do not use this result for diagnosis, clinical "
            + "decisions, or delaying emergency care.";

    private final RestClient mlRestClient;
    private final HospitalRepository hospitalRepository;
    private final FacilityServiceAvailabilityRepository availabilityRepository;

    public BottleneckService(
            RestClient mlRestClient,
            HospitalRepository hospitalRepository,
            FacilityServiceAvailabilityRepository availabilityRepository) {
        this.mlRestClient = mlRestClient;
        this.hospitalRepository = hospitalRepository;
        this.availabilityRepository = availabilityRepository;
    }

    /**
     * ASHA selects a facility and service.
     * Operational indicators are always obtained from the database.
     */
    public BottleneckDto predict(BottleneckPredictionRequest request) {

        if (request == null || request.getFacilityId() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Select a healthcare facility."
            );
        }

        if (request.getServiceCode() == null
                || request.getServiceCode().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Select the required healthcare service."
            );
        }

        Hospital hospital = hospitalRepository
                .findById(request.getFacilityId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "The selected facility was not found."
                ));

        String requestedService = request.getServiceCode().trim();

        Optional<FacilityServiceAvailability> record =
                findServiceRecord(hospital, requestedService);

        if (record.isEmpty()) {
            BottleneckDto dto = baseDto(
                    hospital, null,
                    request.getPatientNeed(),
                    request.getPatientVillage()
            );

            dto.setServiceCode(requestedService);
            return unavailable(
                    dto,
                    "DATA_UNAVAILABLE",
                    "Facility staff have not submitted operational "
                    + "information for this service."
            );
        }

        return assess(
                hospital,
                record.get(),
                request.getPatientNeed(),
                request.getPatientVillage()
        );
    }

    /**
     * Used by facility recommendations so each facility is assessed
     * against the actual service required by the patient.
     */
    public BottleneckDto evaluateHospital(
            Hospital hospital,
            String requiredService) {

        if (hospital == null) {
            return null;
        }

        if (requiredService == null || requiredService.isBlank()) {
            return unavailable(
                    baseDto(hospital, null, null, null),
                    "SERVICE_REQUIRED",
                    "Select the required service before assessing risk."
            );
        }

        Optional<FacilityServiceAvailability> record =
                findServiceRecord(hospital, requiredService);

        if (record.isEmpty()) {
            BottleneckDto dto = baseDto(hospital, null, null, null);
            dto.setServiceCode(requiredService.trim());

            return unavailable(
                    dto,
                    "DATA_UNAVAILABLE",
                    "No service-specific operational data has been "
                    + "submitted by this facility."
            );
        }

        return assess(hospital, record.get(), null, null);
    }

    /**
     * Preserve the existing method signature for callers that do not
     * specify a service. A generic facility-level risk is not generated.
     */
    public BottleneckDto evaluateHospital(Hospital hospital) {

        if (hospital == null) {
            return null;
        }

        return unavailable(
                baseDto(hospital, null, null, null),
                "SERVICE_REQUIRED",
                "A service must be selected before bottleneck risk "
                + "can be assessed."
        );
    }

    /**
     * Return all facilities' service-specific records.
     * Missing records are explicitly marked unavailable.
     */
    public List<BottleneckDto> getFacilityStatuses() {

        List<BottleneckDto> results = new ArrayList<>();

        for (Hospital hospital : hospitalRepository.findAll()) {

            List<FacilityServiceAvailability> records =
                    availabilityRepository
                            .findByHospital_IdOrderByServiceNameAsc(
                                    hospital.getId()
                            );

            if (records.isEmpty()) {
                results.add(unavailable(
                        baseDto(hospital, null, null, null),
                        "DATA_UNAVAILABLE",
                        "No service availability record exists for "
                        + "this facility."
                ));
                continue;
            }

            for (FacilityServiceAvailability record : records) {
                results.add(assess(hospital, record, null, null));
            }
        }

        return results;
    }

    private BottleneckDto assess(
            Hospital hospital,
            FacilityServiceAvailability record,
            String patientNeed,
            String patientVillage) {

        BottleneckDto dto = baseDto(
                hospital, record, patientNeed, patientVillage
        );

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime updated = record.getLastUpdated();

        if (updated == null) {
            return unavailable(
                    dto,
                    "DATA_INCOMPLETE",
                    "The operational record has no update timestamp."
            );
        }

        if (updated.isAfter(now)) {
            return unavailable(
                    dto,
                    "OUTDATED",
                    "The operational record has an invalid future timestamp. "
                    + "Facility staff must verify it."
            );
        }

        long ageMinutes = Duration.between(updated, now).toMinutes();
        dto.setDataAgeMinutes(ageMinutes);

        if (Duration.between(updated, now)
                .compareTo(Duration.ofHours(MAX_DATA_AGE_HOURS)) > 0) {
            return unavailable(
                    dto,
                    "OUTDATED",
                    "Operational data is more than 24 hours old. "
                    + "Ask facility staff to update it."
            );
        }

        String status = normalize(record.getAvailabilityStatus());
        dto.setServiceStatus(status);

        if ("UNAVAILABLE".equals(status)) {
            return unavailable(
                    dto,
                    "SERVICE_UNAVAILABLE",
                    "Facility staff marked this service unavailable."
            );
        }

        if (!"AVAILABLE".equals(status) && !"LIMITED".equals(status)) {
            return unavailable(
                    dto,
                    "DATA_INCOMPLETE",
                    "Facility staff have not confirmed the service "
                    + "availability status."
            );
        }

        if (!validPercent(dto.getPatientDemand())
                || !validPercent(dto.getStaffWorkload())
                || !validPercent(dto.getMedicineStock())
                || !validPercent(dto.getDiagnosticAvailability())
                || !validPercent(dto.getEquipmentAvailability())
                || !validDowntime(dto.getEquipmentDowntime())
                || !validPercent(dto.getServiceCapacity())) {

            return unavailable(
                    dto,
                    "DATA_INCOMPLETE",
                    "One or more required operational indicators are missing "
                    + "or outside the allowed range. Facility staff must "
                    + "complete all seven indicators."
            );
        }

        return callModel(dto);
    }

    private BottleneckDto callModel(BottleneckDto dto) {

        Map<String, Object> payload = new LinkedHashMap<>();

        payload.put("patient_demand", dto.getPatientDemand());
        payload.put("staff_workload", dto.getStaffWorkload());
        payload.put("medicine_stock", dto.getMedicineStock());
        payload.put(
                "diagnostic_availability",
                dto.getDiagnosticAvailability()
        );
        payload.put(
                "equipment_availability",
                dto.getEquipmentAvailability()
        );
        payload.put("equipment_downtime", dto.getEquipmentDowntime());
        payload.put("service_capacity", dto.getServiceCapacity());
        payload.put("facility_id", dto.getFacilityId());
        payload.put("facility_name", dto.getFacilityName());
        payload.put("service_code", dto.getServiceCode());
        payload.put("service_name", dto.getServiceName());

        final Map<String, Object> response;

        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> body = mlRestClient.post()
                    .uri("/predict")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .retrieve()
                    .body(Map.class);

            response = body;

        } catch (Exception ex) {
            return unavailable(
                    dto,
                    "MODEL_UNAVAILABLE",
                    "The AI service did not respond. No risk score or "
                    + "probability has been generated."
            );
        }

        if (response == null || response.get("predicted_risk") == null) {
            return unavailable(
                    dto,
                    "MODEL_UNAVAILABLE",
                    "The AI service did not return a prediction."
            );
        }

        String risk = normalize(
                String.valueOf(response.get("predicted_risk"))
        );

        if (!List.of("LOW", "MEDIUM", "HIGH").contains(risk)) {
            return unavailable(
                    dto,
                    "MODEL_UNAVAILABLE",
                    "The AI service returned an unrecognised risk category."
            );
        }

        Double probability = probability(response.get("prediction_probability"));

        dto.setPredictedRisk(risk);
        dto.setPredictionProbability(probability);
        dto.setProbabilitiesBreakdown(
                readProbabilityBreakdown(
                        response.get("probabilities_breakdown")
                )
        );
        dto.setTopContributingFactors(
                readStringList(response.get("top_contributing_factors"))
        );
        dto.setEarlyWarning(
                nullableString(response.get("early_warning"))
        );
        dto.setSuggestedActions(
                readStringList(response.get("suggested_actions"))
        );
        dto.setOperationalStatus(switch (risk) {
            case "HIGH" -> "BOTTLENECK_RISK";
            case "MEDIUM" -> "WATCH";
            default -> "NORMAL";
        });
        dto.setDataStatus("CURRENT");
        dto.setMessage(
                "Prediction generated from current, complete, "
                + "facility-reported operational data."
        );
        dto.setEvaluatedAt(LocalDateTime.now());
        dto.setResearchDisclaimer(DISCLAIMER);

        return dto;
    }

    /**
     * Match codes such as PHARMACY or LAB_DIAGNOSTICS, and human-readable
     * names such as Pharmacy or Laboratory and Diagnostics.
     */
    private Optional<FacilityServiceAvailability> findServiceRecord(
            Hospital hospital,
            String requestedService) {

        String target = normalizeService(requestedService);

        return availabilityRepository
                .findByHospital_IdOrderByServiceNameAsc(hospital.getId())
                .stream()
                .filter(record ->
                        target.equals(normalizeService(record.getServiceCode()))
                        || target.equals(normalizeService(record.getServiceName()))
                )
                .findFirst();
    }

    private String normalizeService(String value) {

        if (value == null) {
            return "";
        }

        String normalized = value.trim()
                .toUpperCase(Locale.ROOT)
                .replaceAll("[^A-Z0-9]", "");

        return switch (normalized) {
            case "GENERAL", "OPD", "GENERALOUTPATIENT" -> "GENERALOPD";
            case "MATERNALANDCHILD", "MATERNALCHILD", "MCH" ->
                    "MATERNALCHILD";
            case "MEDICINE", "MEDICINES", "DRUGS" -> "PHARMACY";
            case "LAB", "LABORATORY", "DIAGNOSTICS" -> "LABDIAGNOSTICS";
            case "XRAY", "X" -> "IMAGING";
            default -> normalized;
        };
    }

    private BottleneckDto baseDto(
            Hospital hospital,
            FacilityServiceAvailability record,
            String patientNeed,
            String patientVillage) {

        BottleneckDto.BottleneckDtoBuilder builder = BottleneckDto.builder()
                .facilityId(hospital.getId())
                .facilityName(hospital.getHospitalName())
                .facilityLevel(hospital.getFacilityLevel())
                .location(joinLocation(
                        hospital.getVillage(),
                        hospital.getTaluka(),
                        hospital.getDistrict()
                ))
                .patientNeed(patientNeed)
                .patientVillage(patientVillage)
                .dataSource(record == null ? null : record.getDataSource())
                .evaluatedAt(LocalDateTime.now())
                .researchDisclaimer(DISCLAIMER);

        if (record != null) {
            builder.serviceCode(record.getServiceCode())
                    .serviceName(record.getServiceName())
                    .serviceStatus(record.getAvailabilityStatus())
                    .lastUpdated(record.getLastUpdated())
                    .patientDemand(toDouble(record.getPatientDemandIndex()))
                    .staffWorkload(toDouble(record.getStaffWorkloadPercent()))
                    .medicineStock(toDouble(record.getMedicineStockPercent()))
                    .diagnosticAvailability(
                            toDouble(record.getDiagnosticAvailabilityPercent())
                    )
                    .equipmentAvailability(
                            toDouble(record.getEquipmentAvailabilityPercent())
                    )
                    .equipmentDowntime(record.getEquipmentDowntimeHours())
                    .serviceCapacity(
                            toDouble(record.getServiceCapacityPercent())
                    );
        }

        return builder.build();
    }

    /**
     * Keep verified source indicators for troubleshooting, but clear all
     * prediction results when a prediction cannot be issued.
     */
    private BottleneckDto unavailable(
            BottleneckDto dto,
            String dataStatus,
            String message) {

        dto.setDataStatus(dataStatus);
        dto.setMessage(message);
        dto.setPredictedRisk(null);
        dto.setPredictionProbability(null);
        dto.setProbabilitiesBreakdown(null);
        dto.setTopContributingFactors(null);
        dto.setEarlyWarning(null);
        dto.setSuggestedActions(null);
        dto.setOperationalStatus(null);
        dto.setEvaluatedAt(LocalDateTime.now());
        dto.setResearchDisclaimer(DISCLAIMER);

        return dto;
    }

    private boolean validPercent(Double value) {
        return value != null && Double.isFinite(value)
                && value >= 0.0 && value <= 100.0;
    }

    private boolean validDowntime(Double value) {
        return value != null && Double.isFinite(value)
                && value >= 0.0 && value <= 72.0;
    }

    private Double toDouble(Integer value) {
        return value == null ? null : value.doubleValue();
    }

    private Double probability(Object value) {

        Double result = toNullableDouble(value);

        if (result == null) {
            return null;
        }

        if (result > 1.0 && result <= 100.0) {
            result = result / 100.0;
        }

        return result >= 0.0 && result <= 1.0 ? result : null;
    }

    private Map<String, Double> readProbabilityBreakdown(Object value) {

        Map<String, Double> result = new LinkedHashMap<>();

        if (!(value instanceof Map<?, ?> map)) {
            return result;
        }

        for (Map.Entry<?, ?> entry : map.entrySet()) {
            Double number = probability(entry.getValue());

            if (number != null) {
                result.put(String.valueOf(entry.getKey()), number);
            }
        }

        return result;
    }

    private Double toNullableDouble(Object value) {

        if (!(value instanceof Number number)) {
            return null;
        }

        double result = number.doubleValue();

        return Double.isFinite(result) ? result : null;
    }

    private List<String> readStringList(Object value) {

        List<String> result = new ArrayList<>();

        if (value instanceof List<?> list) {
            for (Object item : list) {
                if (item != null && !String.valueOf(item).isBlank()) {
                    result.add(String.valueOf(item));
                }
            }
        }

        return result;
    }

    private String nullableString(Object value) {
        if (value == null) {
            return null;
        }

        String text = String.valueOf(value).trim();

        return text.isEmpty() || "null".equalsIgnoreCase(text)
                ? null : text;
    }

    private String normalize(String value) {
        return value == null
                ? "" : value.trim().toUpperCase(Locale.ROOT);
    }

    private String joinLocation(
            String village,
            String taluka,
            String district) {

        List<String> parts = new ArrayList<>();

        if (village != null && !village.isBlank()) {
            parts.add(village.trim());
        }
        if (taluka != null && !taluka.isBlank()) {
            parts.add(taluka.trim());
        }
        if (district != null && !district.isBlank()) {
            parts.add(district.trim());
        }

        return String.join(", ", parts);
    }

    /**
     * Return live metrics only. Never claim fabricated model accuracy.
     */
    public Map<String, Object> getModelMetrics() {

        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> result = mlRestClient.get()
                    .uri("/model-metrics")
                    .retrieve()
                    .body(Map.class);

            if (result != null) {
                return result;
            }
        } catch (Exception ignored) {
            // Return the explicit unavailable state below.
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("status", "unavailable");
        result.put(
                "message",
                "Model metrics cannot be retrieved because the AI service "
                + "is unavailable."
        );
        result.put("research_disclaimer", DISCLAIMER);

        return result;
    }

    /**
     * Return live feature importance only.
     */
    public Map<String, Object> getFeatureImportance() {

        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> result = mlRestClient.get()
                    .uri("/feature-importance")
                    .retrieve()
                    .body(Map.class);

            if (result != null) {
                return result;
            }
        } catch (Exception ignored) {
            // Return the explicit unavailable state below.
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("status", "unavailable");
        result.put(
                "message",
                "Feature importance cannot be retrieved because the AI "
                + "service is unavailable."
        );
        result.put("research_disclaimer", DISCLAIMER);

        return result;
    }
}