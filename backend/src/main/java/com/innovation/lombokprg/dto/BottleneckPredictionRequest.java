package com.innovation.lombokprg.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Request sent by ASHA when checking a facility's bottleneck risk.
 *
 * ASHA selects a facility and service and provides navigation context.
 * Operational indicators must come from the facility-staff record,
 * not from values entered in the ASHA browser.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class BottleneckPredictionRequest {

    private Long facilityId;

    private String serviceCode;

    private String patientNeed;

    private String patientVillage;
}