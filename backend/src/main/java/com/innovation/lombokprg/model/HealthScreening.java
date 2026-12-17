package com.innovation.lombokprg.model;

import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import lombok.Data;

@Data
@Entity
@JsonIgnoreProperties({ "hibernateLazyInitializer", "handler" })
public class HealthScreening {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "patient_id", nullable = false)
    private Patient patient;

    private Integer age;

    private String gender;

    private Double temperature;

    private Integer systolicBp;

    private Integer diastolicBp;

    @Column(length = 1000)
    private String symptoms;

    private Integer symptomDurationHours;

    private Boolean breathingDifficulty;

    private Boolean chestPain;

    private Boolean severeWeakness;

    private Boolean highFever;

    private Boolean pregnancyRelatedConcern;

    @Column(length = 1000)
    private String otherWarningSigns;

    private LocalDateTime screeningDate = LocalDateTime.now();

    @ManyToOne
    @JoinColumn(name = "created_by_id")
    private User createdBy;

    private Double riskScore;

    private String riskLevel;

    @Column(length = 2000)
    private String recommendation;

    @Column(length = 2000)
    private String contributingFactors;

    private String predictionSource;

    @ManyToOne
    @JoinColumn(name = "recommended_hospital_id")
    private Hospital recommendedHospital;
}
