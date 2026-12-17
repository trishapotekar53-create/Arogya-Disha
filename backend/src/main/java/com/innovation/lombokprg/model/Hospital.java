package com.innovation.lombokprg.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.validation.constraints.NotBlank;

import lombok.Data;

@Data
@Entity
@JsonIgnoreProperties({ "hibernateLazyInitializer", "handler" })
public class Hospital {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Hospital name is required")
    private String hospitalName;

    @NotBlank(message = "Village is required")
    private String village;

    @NotBlank(message = "Taluka is required")
    private String taluka;

    @NotBlank(message = "District is required")
    private String district;

    @NotBlank(message = "Contact number is required")
    private String contactNumber;

    @NotBlank(message = "Hospital type is required")
    private String hospitalType;

    private Boolean emergencyAvailable;

    private String facilityLevel;

    @Column(length = 1000)
    private String availableServices;

    @Column(length = 500)
    private String specialties;

    private Boolean specialistAvailable;

    private Boolean oxygenSupport;

    private Boolean ambulanceSupport;

    /*
     * GPS coordinates of the government/public healthcare facility.
     * Used for map display, navigation and optional travel-distance
     * consideration in smart facility recommendation.
     */
    private Double latitude;

    private Double longitude;
}