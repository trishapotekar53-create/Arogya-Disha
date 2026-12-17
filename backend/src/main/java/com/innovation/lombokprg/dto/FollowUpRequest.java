package com.innovation.lombokprg.dto;

import java.time.LocalDate;

import lombok.Data;

@Data
public class FollowUpRequest {

    private Long patientId;

    private Long referralId;

    private Long appointmentId;

    private LocalDate dueDate;

    private String followUpType;

    private String notes;
}
