package com.innovation.lombokprg.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class AppointmentDto {

    private Long id;

    private Long patientId;

    @NotBlank(message = "Appointment date cannot be blank")
    private String appointmentDate;

    private String status;
}