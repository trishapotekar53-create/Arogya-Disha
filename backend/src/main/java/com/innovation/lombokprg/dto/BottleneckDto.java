package com.innovation.lombokprg.dto;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BottleneckDto {

    // Facility details
    private Long facilityId;
    private String facilityName;
    private String facilityLevel;
    private String location;

    // Selected healthcare service
    private String serviceCode;
    private String serviceName;
    private String serviceStatus;

    /*
     * Data status values:
     * CURRENT
     * OUTDATED
     * DATA_UNAVAILABLE
     * DATA_INCOMPLETE
     * SERVICE_UNAVAILABLE
     * MODEL_UNAVAILABLE
     */
    private String dataStatus;
    private String dataSource;
    private LocalDateTime lastUpdated;
    private Long dataAgeMinutes;
    private String message;

    // ASHA's navigation context
    private String patientNeed;
    private String patientVillage;

    /*
     * Operational indicators are read from the facility's
     * saved service-availability record.
     *
     * They are not supplied by the ASHA prediction request.
     */
    private Double patientDemand;
    private Double staffWorkload;
    private Double medicineStock;
    private Double diagnosticAvailability;
    private Double equipmentAvailability;

    // Equipment downtime is measured in hours.
    private Double equipmentDowntime;

    private Double serviceCapacity;

    /*
     * AI results must remain null if operational data is
     * missing/outdated or the AI model is unavailable.
     */
    private String predictedRisk;
    private Double predictionProbability;
    private Map<String, Double> probabilitiesBreakdown;
    private List<String> topContributingFactors;
    private String earlyWarning;
    private List<String> suggestedActions;

    // Overall service status and evaluation time
    private String operationalStatus;
    private LocalDateTime evaluatedAt;

    // Research transparency
    private String researchDisclaimer;
}