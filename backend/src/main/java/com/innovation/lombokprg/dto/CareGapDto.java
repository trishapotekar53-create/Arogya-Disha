package com.innovation.lombokprg.dto;

import lombok.Data;

@Data
public class CareGapDto {

    private Long patientId;

    private String patientName;

    private String category;

    private String message;

    private String severity;

    private String riskLevel;
}
