package com.innovation.lombokprg.dto;

import java.time.LocalDate;
import java.time.LocalTime;

import lombok.Data;

@Data
public class AppointmentBookRequest {

    private Long patientId;

    private Long hospitalId;

    private Long referralId;

    private Long screeningId;

    private LocalDate appdate;

    private LocalTime apptime;

    private String complaints;
}
