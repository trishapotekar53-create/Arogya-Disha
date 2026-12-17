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
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
@Entity
@JsonIgnoreProperties({ "hibernateLazyInitializer", "handler" })
public class Referral {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "patient_id")
    private Patient patient;

    @ManyToOne
    @JoinColumn(name = "from_hospital_id")
    private Hospital fromHospital;

    @ManyToOne
    @JoinColumn(name = "to_hospital_id")
    private Hospital toHospital;

    @NotBlank(message = "Reason is required")
    private String reason;

    @NotBlank(message = "Referral Status is required")
    private String referralStatus;

    private LocalDateTime referralTime = LocalDateTime.now();

    @ManyToOne
    @JoinColumn(name = "screening_id")
    private HealthScreening screening;

    @ManyToOne
    @JoinColumn(name = "created_by_id")
    private User createdBy;

    @ManyToOne
    @JoinColumn(name = "appointment_id")
    @com.fasterxml.jackson.annotation.JsonIgnore
    private Appointment appointment;

    @Column(length = 1000)
    private String notes;

    private LocalDateTime statusUpdatedAt = LocalDateTime.now();
}
