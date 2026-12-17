package com.innovation.lombokprg.dto;

import lombok.Data;

@Data
public class ReferralCreateRequest {

    private Long patientId;

    private Long fromHospitalId;

    private Long toHospitalId;

    private Long screeningId;

    private String reason;

    private String notes;
}
