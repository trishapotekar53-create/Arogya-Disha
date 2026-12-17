package com.innovation.lombokprg.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import org.springframework.stereotype.Service;

import com.innovation.lombokprg.dto.BottleneckDto;
import com.innovation.lombokprg.dto.FacilityRecommendationDto;
import com.innovation.lombokprg.model.CareStatus;
import com.innovation.lombokprg.model.Hospital;
import com.innovation.lombokprg.model.HospitalResource;
import com.innovation.lombokprg.model.Patient;
import com.innovation.lombokprg.repository.HospitalRepository;
import com.innovation.lombokprg.repository.HospitalResourceRepository;

@Service
public class FacilityRecommendationService {

    private final HospitalRepository hospitalRepository;
    private final HospitalResourceRepository resourceRepository;
    private final BottleneckService bottleneckService;

    public FacilityRecommendationService(
            HospitalRepository hospitalRepository,
            HospitalResourceRepository resourceRepository,
            BottleneckService bottleneckService) {

        this.hospitalRepository = hospitalRepository;
        this.resourceRepository = resourceRepository;
        this.bottleneckService = bottleneckService;
    }

    public List<FacilityRecommendationDto> recommend(
            Patient patient,
            String riskLevel,
            String requiredService) {

        List<Hospital> hospitals = hospitalRepository.findAll();
        List<FacilityRecommendationDto> ranked = new ArrayList<>();

        for (Hospital hospital : hospitals) {

            HospitalResource resource = resourceRepository
                    .findByHospital(hospital)
                    .orElse(null);

            List<String> reasons = new ArrayList<>();

            int serviceScore =
                    scoreService(hospital, requiredService, reasons);
            int urgencyScore =
                    scoreUrgency(hospital, riskLevel, reasons);
            int resourceScore =
                    scoreResources(resource, riskLevel, reasons);
            int capabilityScore =
                    scoreCapability(hospital, reasons);
            int locationScore =
                    scoreLocation(hospital, patient, reasons);

            /*
             * Unknown risk remains null. It is not treated as LOW.
             */
            String bottleneckRisk = null;
            String bottleneckStatus = "DATA_UNAVAILABLE";
            String bottleneckWarning = null;
            String operationalNotice =
                    "No verified service-specific bottleneck assessment "
                    + "is available for this facility.";

            int bottleneckAdjustment = 0;

            try {
                BottleneckDto profile =
                        bottleneckService.evaluateHospital(
                                hospital,
                                requiredService
                        );

                if (profile != null) {

                    String risk = profile.getPredictedRisk();

                    if (risk != null) {
                        risk = risk.trim().toUpperCase(Locale.ROOT);
                    }

                    operationalNotice = profile.getMessage();

                    if ("LOW".equals(risk)
                            || "MEDIUM".equals(risk)
                            || "HIGH".equals(risk)) {

                        bottleneckRisk = risk;

                        if ("HIGH".equals(risk)) {
                            bottleneckStatus = "BOTTLENECK_RISK";
                            bottleneckWarning =
                                    "Potential bottleneck risk identified. "
                                    + "Verify current service availability.";

                            reasons.add(
                                    "AI-reported high bottleneck risk"
                            );

                            if (!CareStatus.RISK_EMERGENCY.equalsIgnoreCase(
                                    riskLevel)) {
                                bottleneckAdjustment = -6;
                            }

                        } else if ("MEDIUM".equals(risk)) {
                            bottleneckStatus = "WATCH";
                            reasons.add(
                                    "AI-reported moderate bottleneck risk"
                            );

                        } else {
                            bottleneckStatus = "NORMAL";
                            reasons.add(
                                    "AI-reported low bottleneck risk"
                            );
                            bottleneckAdjustment = 4;
                        }

                    } else {
                        // Retain the actual unavailable/incomplete status.
                        bottleneckStatus = profile.getDataStatus();

                        if (bottleneckStatus == null) {
                            bottleneckStatus = "DATA_UNAVAILABLE";
                        }
                    }
                }

            } catch (Exception ex) {
                bottleneckRisk = null;
                bottleneckStatus = "MODEL_UNAVAILABLE";
                bottleneckWarning = null;
                operationalNotice =
                        "Bottleneck prediction is unavailable. "
                        + "Risk has not been established.";
            }

            int total = serviceScore
                    + urgencyScore
                    + resourceScore
                    + capabilityScore
                    + locationScore
                    + bottleneckAdjustment;

            total = Math.max(10, Math.min(100, total));

            FacilityRecommendationDto dto =
                    new FacilityRecommendationDto();

            dto.setFacility(hospital);
            dto.setResources(resource);
            dto.setMatchScore(total);
            dto.setReasons(reasons);
            dto.setEmergencySupport(
                    Boolean.TRUE.equals(hospital.getEmergencyAvailable())
            );
            dto.setServices(hospital.getAvailableServices());
            dto.setBottleneckRisk(bottleneckRisk);
            dto.setBottleneckStatus(bottleneckStatus);
            dto.setBottleneckWarning(bottleneckWarning);
            dto.setOperationalNotice(operationalNotice);

            ranked.add(dto);
        }

        ranked.sort(
                Comparator.comparingInt(
                        FacilityRecommendationDto::getMatchScore
                ).reversed()
        );

        if (!ranked.isEmpty()) {
            ranked.get(0).setBestMatch(true);
        }

        return ranked;
    }

    private int scoreService(
            Hospital hospital,
            String requiredService,
            List<String> reasons) {

        String services = safe(hospital.getAvailableServices())
                + " "
                + safe(hospital.getSpecialties())
                + " "
                + safe(hospital.getHospitalType());

        if (requiredService == null || requiredService.isBlank()) {
            reasons.add("General outpatient services considered");
            return 18;
        }

        if (contains(services, requiredService)
                || contains(services, "general")) {
            reasons.add("Required service appears to be available");
            return 25;
        }

        reasons.add("Partial service match");
        return 10;
    }

    private int scoreUrgency(
            Hospital hospital,
            String riskLevel,
            List<String> reasons) {

        int levelRank = facilityRank(hospital.getFacilityLevel());
        String risk = riskLevel == null
                ? CareStatus.RISK_LOW
                : riskLevel.toUpperCase(Locale.ROOT);

        boolean emergency =
                Boolean.TRUE.equals(hospital.getEmergencyAvailable());

        if (CareStatus.RISK_EMERGENCY.equals(risk)) {

            if (emergency && levelRank >= 5) {
                reasons.add("Higher-level facility with emergency support");
                return 25;
            }

            if (emergency) {
                reasons.add("Emergency support reported");
                return 16;
            }

            return 4;
        }

        if (CareStatus.RISK_HIGH.equals(risk)) {

            if (levelRank >= 4) {
                reasons.add("Higher-level facility for high-risk needs");
                return 22 + (emergency ? 3 : 0);
            }

            if (levelRank >= 2) {
                reasons.add("Potential stabilization and referral capability");
                return 12;
            }

            return 6;
        }

        if (CareStatus.RISK_MEDIUM.equals(risk)) {

            if (levelRank >= 1 && levelRank <= 4) {
                reasons.add("Facility level considered for medium-risk needs");
                return 20;
            }

            return 12;
        }

        if (levelRank <= 2) {
            reasons.add("Lower-level facility considered for low-risk needs");
            return 22;
        }

        return 10;
    }

    private int scoreResources(
            HospitalResource resource,
            String riskLevel,
            List<String> reasons) {

        if (resource == null) {
            reasons.add("Facility resource information is unavailable");
            return 6;
        }

        int score = 0;

        // HospitalResource defines these fields as primitive int values.
        if (resource.getAvailableBeds() > 0) {
            score += 6;
            reasons.add("Beds reported available");
        }

        if (resource.getAvailableDoctors() > 0) {
            score += 6;
            reasons.add("Doctors reported available");
        }

        if (resource.getOxygenCylinders() > 0) {
            score += 4;
            reasons.add("Oxygen reported available");
        }

        if (resource.getAmbulances() > 0) {
            score += 4;
            reasons.add("Ambulance reported available");
        }

        if (CareStatus.RISK_EMERGENCY.equalsIgnoreCase(riskLevel)
                && resource.getAvailableICUBeds() > 0) {
            score += 4;
            reasons.add("ICU beds reported available");
        }

        return Math.min(20, score);
    }

    private int scoreCapability(
            Hospital hospital,
            List<String> reasons) {

        int score = 6;

        if (Boolean.TRUE.equals(hospital.getSpecialistAvailable())) {
            score += 8;
            reasons.add("Specialist availability reported");
        }

        if (Boolean.TRUE.equals(hospital.getOxygenSupport())) {
            score += 3;
        }

        if (Boolean.TRUE.equals(hospital.getAmbulanceSupport())) {
            score += 3;
        }

        return Math.min(20, score);
    }

    private int scoreLocation(
            Hospital hospital,
            Patient patient,
            List<String> reasons) {

        if (patient == null) {
            return 6;
        }

        if (equalsIgnore(hospital.getTaluka(), patient.getTaluka())) {
            reasons.add("Same taluka");
            return 10;
        }

        if (equalsIgnore(hospital.getDistrict(), patient.getDistrict())) {
            reasons.add("Same district");
            return 8;
        }

        return 4;
    }

    private int facilityRank(String level) {

        if (level == null) {
            return 2;
        }

        return switch (level.toUpperCase(Locale.ROOT)) {
            case "SUB_CENTRE" -> 0;
            case "PHC" -> 1;
            case "CHC" -> 2;
            case "RURAL_HOSPITAL" -> 3;
            case "SUB_DISTRICT_HOSPITAL" -> 4;
            case "DISTRICT_HOSPITAL" -> 5;
            case "MEDICAL_COLLEGE" -> 6;
            default -> 2;
        };
    }

    private boolean contains(String haystack, String needle) {
        return haystack.toLowerCase(Locale.ROOT)
                .contains(needle.toLowerCase(Locale.ROOT));
    }

    private boolean equalsIgnore(String first, String second) {

        if (first == null || second == null) {
            return false;
        }

        return first.trim().equalsIgnoreCase(second.trim());
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }
}