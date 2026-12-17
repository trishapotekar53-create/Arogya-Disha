package com.innovation.lombokprg.dto;

import java.util.List;

import com.innovation.lombokprg.model.Hospital;
import com.innovation.lombokprg.model.HospitalResource;

import lombok.Data;

@Data
public class FacilityRecommendationDto {

    private Hospital facility;

    private HospitalResource resources;

    private int matchScore;

    private List<String> reasons;

    private boolean emergencySupport;

    private String services;

    private boolean bestMatch;

    // Operational Bottleneck Information
    private String bottleneckRisk; // LOW, MEDIUM, HIGH
    private String bottleneckStatus; // NORMAL, WATCH, BOTTLENECK_RISK
    private String bottleneckWarning;
    private String operationalNotice;
}
