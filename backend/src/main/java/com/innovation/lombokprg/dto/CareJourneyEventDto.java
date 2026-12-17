package com.innovation.lombokprg.dto;

import java.time.LocalDateTime;

import lombok.Data;

@Data
public class CareJourneyEventDto {

    private String event;

    private LocalDateTime occurredAt;

    private String status;

    private String facilityName;

    private String notes;
}
