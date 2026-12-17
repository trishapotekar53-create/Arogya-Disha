package com.innovation.lombokprg.dto;

import java.util.List;

import lombok.Data;

@Data
public class RiskPredictionResult {

    private double riskScore;

    private String riskLevel;

    private List<String> contributingFactors;

    private String recommendation;

    private String source;

    private String disclaimer;
}
