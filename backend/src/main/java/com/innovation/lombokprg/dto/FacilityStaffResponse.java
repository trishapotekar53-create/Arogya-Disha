package com.innovation.lombokprg.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class FacilityStaffResponse {

    private Long id;
    private String username;
    private String fullName;
    private String email;
    private String phone;
    private String role;

    private Long hospitalId;
    private String hospitalName;
    private String facilityLevel;
    private String location;
}