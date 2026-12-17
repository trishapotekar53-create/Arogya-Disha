package com.innovation.lombokprg.model;

import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import jakarta.persistence.*;
import lombok.Data;

@Data
@Entity
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
public class ScreeningRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Citizen who requested assistance
    @ManyToOne
    @JoinColumn(name = "citizen_id", nullable = false)
    private User citizen;

    // Patient record connected to this request
    @ManyToOne
    @JoinColumn(name = "patient_id")
    private Patient patient;

    // ASHA who accepted the request
    @ManyToOne
    @JoinColumn(name = "asha_id")
    private User asha;

    /*
     * PENDING
     * ACCEPTED
     * IN_PROGRESS
     * COMPLETED
     * CANCELLED
     */
    private String status = "PENDING";

    // Video screening room
    private String roomId;

    private LocalDateTime requestedAt = LocalDateTime.now();

    private LocalDateTime acceptedAt;

    private LocalDateTime startedAt;

    private LocalDateTime completedAt;
}