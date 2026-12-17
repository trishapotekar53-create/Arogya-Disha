package com.innovation.lombokprg.dto;

import lombok.Data;

@Data
public class HealthScreeningRequest {

    private Long patientId;

    private Integer age;

    private String gender;

    private Double temperature;

    private Integer systolicBp;

    private Integer diastolicBp;

    private String symptoms;

    private Integer symptomDurationHours;

    private Boolean breathingDifficulty;

    private Boolean chestPain;

    private Boolean severeWeakness;

    private Boolean highFever;

    private Boolean pregnancyRelatedConcern;

    private String otherWarningSigns;

    private String requiredService;
}
