package com.innovation.lombokprg.dto;

import java.time.LocalDateTime;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

@Data
public class FacilityServiceAvailabilityDto {

    private Long id;

    private Long facilityId;
    private String facilityName;

    @NotBlank
    @Pattern(
        regexp = "(?i)^(GENERAL_OPD|MATERNAL_CHILD|PHARMACY|" +
                 "LAB_DIAGNOSTICS|IMAGING|EMERGENCY|" +
                 "VACCINATION|DENTAL|SURGERY|OTHER)$",
        message = "Unsupported service code"
    )
    private String serviceCode;

    @NotBlank
    private String serviceName;

    @NotBlank
    @Pattern(
        regexp = "(?i)^(AVAILABLE|LIMITED|UNAVAILABLE|UNKNOWN)$",
        message = "Invalid availability status"
    )
    private String availabilityStatus;

    @Min(0)
    private Integer totalDoctors;

    @Min(0)
    private Integer availableDoctors;

    @Min(0)
    private Integer patientsWaiting;

    @Min(0)
    private Integer estimatedWaitMinutes;

    @Min(0)
    private Integer availableAppointmentSlots;

    @Min(0)
    @Max(100)
    private Integer patientDemandIndex;

    @Min(0)
    @Max(100)
    private Integer staffWorkloadPercent;

    @Min(0)
    @Max(100)
    private Integer medicineStockPercent;

    @Min(0)
    @Max(100)
    private Integer diagnosticAvailabilityPercent;

    @Min(0)
    @Max(100)
    private Integer equipmentAvailabilityPercent;

    @DecimalMin("0.0")
    @DecimalMax("72.0")
    private Double equipmentDowntimeHours;

    @Min(0)
    @Max(100)
    private Integer serviceCapacityPercent;

    private String operationalNotes;
    private String updatedByUsername;
    private String dataSource;
    private LocalDateTime lastUpdated;
}