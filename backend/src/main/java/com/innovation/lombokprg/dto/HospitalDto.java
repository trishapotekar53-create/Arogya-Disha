package com.innovation.lombokprg.dto;

import lombok.Data;

@Data
public class HospitalDto {

    private Long id;

    private String hospitalName;

    private String village;

    private String taluka;

    private String district;

    private String contactNumber;

    private String hospitalType;

    private Boolean emergencyAvailable;

    private String facilityLevel;

    private String availableServices;

    private String specialties;

    private Boolean specialistAvailable;

    private Boolean oxygenSupport;

    private Boolean ambulanceSupport;

    /*
     * GPS coordinates of the healthcare facility.
     */
    private Double latitude;

    private Double longitude;
}