package com.innovation.lombokprg.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ReferralDto {

    private Long id;

    private Long patientId;

    @NotBlank(message = "Referral details cannot be blank")
    private String referralDetails;

    private String referredTo;
}