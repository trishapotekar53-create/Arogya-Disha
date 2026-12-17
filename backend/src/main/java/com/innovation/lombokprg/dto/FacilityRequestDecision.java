package com.innovation.lombokprg.dto;

import java.time.LocalDate;
import java.time.LocalTime;

import lombok.Data;

@Data
public class FacilityRequestDecision {

    // APPROVE or DECLINE
    private String decision;

    // Required when decision is APPROVE.
    private LocalDate appdate;
    private LocalTime apptime;

    private String complaints;
    private String responseNotes;
}