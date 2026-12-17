package com.innovation.lombokprg.controller;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.innovation.lombokprg.dto.FacilityStaffResponse;
import com.innovation.lombokprg.model.Hospital;
import com.innovation.lombokprg.model.User;
import com.innovation.lombokprg.service.CurrentUserService;

@RestController
@RequestMapping("/api/facility-staff")
@PreAuthorize("hasRole('FACILITY_STAFF')")
public class FacilityStaffController {

    private final CurrentUserService currentUserService;

    public FacilityStaffController(
            CurrentUserService currentUserService) {
        this.currentUserService = currentUserService;
    }

    @GetMapping("/me")
    public FacilityStaffResponse getMyFacility() {

        User user = currentUserService.requireUser();

        Hospital hospital = user.getAssignedHospital();

        if (hospital == null) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "No facility has been assigned to this staff account. Contact Admin.");
        }

        String location = String.join(", ",
                hospital.getVillage(),
                hospital.getTaluka(),
                hospital.getDistrict());

        return FacilityStaffResponse.builder()
                .id(user.getId())
                .username(user.getUsername())
                .fullName(user.getFullName())
                .role(user.getRole())
                .hospitalId(hospital.getId())
                .hospitalName(hospital.getHospitalName())
                .facilityLevel(hospital.getFacilityLevel())
                .location(location)
                .build();
    }
}