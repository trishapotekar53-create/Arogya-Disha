package com.innovation.lombokprg.dto;

import java.time.LocalDateTime;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class FacilityRequestDto {

    private Long referralId;

    private Long patientId;
    private String patientName;
    private Integer patientAge;
    private String patientGender;
    private String patientPhone;
    private String patientVillage;

    private Long facilityId;
    private String facilityName;

    private String reason;
    private String notes;
    private String status;

    private LocalDateTime requestedAt;
}