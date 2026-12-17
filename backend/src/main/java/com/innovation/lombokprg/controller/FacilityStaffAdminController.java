package com.innovation.lombokprg.controller;

import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import com.innovation.lombokprg.dto.FacilityStaffCreateRequest;
import com.innovation.lombokprg.dto.FacilityStaffResponse;
import com.innovation.lombokprg.model.Hospital;
import com.innovation.lombokprg.model.User;
import com.innovation.lombokprg.repository.HospitalRepository;
import com.innovation.lombokprg.repository.UserRepository;

@RestController
@RequestMapping("/api/admin/facility-staff")
@PreAuthorize("hasRole('ADMIN')")
public class FacilityStaffAdminController {

    private final UserRepository userRepository;
    private final HospitalRepository hospitalRepository;
    private final PasswordEncoder passwordEncoder;

    public FacilityStaffAdminController(
            UserRepository userRepository,
            HospitalRepository hospitalRepository,
            PasswordEncoder passwordEncoder) {

        this.userRepository = userRepository;
        this.hospitalRepository = hospitalRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @PostMapping
    public ResponseEntity<FacilityStaffResponse> createStaff(
            @Valid @RequestBody FacilityStaffCreateRequest request) {

        String username = request.getUsername().trim();

        if (userRepository.findByUsername(username).isPresent()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Username already exists");
        }

        Hospital hospital = hospitalRepository
                .findById(request.getHospitalId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Selected hospital was not found"));

        User staff = new User();
        staff.setUsername(username);
        staff.setPassword(
                passwordEncoder.encode(request.getPassword()));
        staff.setRole("FACILITY_STAFF");
        staff.setFullName(request.getFullName().trim());
        staff.setEmail(request.getEmail());
        staff.setPhone(request.getPhone());
        staff.setAssignedHospital(hospital);

        User saved = userRepository.save(staff);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(toResponse(saved));
    }

    @GetMapping
    public List<FacilityStaffResponse> getStaff() {

        return userRepository.findByRole("FACILITY_STAFF")
                .stream()
                .map(this::toResponse)
                .toList();
    }

    private FacilityStaffResponse toResponse(User user) {

        Hospital hospital = user.getAssignedHospital();

        String location = null;

        if (hospital != null) {
            location = String.join(", ",
                    hospital.getVillage(),
                    hospital.getTaluka(),
                    hospital.getDistrict());
        }

        return FacilityStaffResponse.builder()
                .id(user.getId())
                .username(user.getUsername())
                .fullName(user.getFullName())
                .email(user.getEmail())
                .phone(user.getPhone())
                .role(user.getRole())
                .hospitalId(hospital != null ? hospital.getId() : null)
                .hospitalName(
                        hospital != null
                                ? hospital.getHospitalName()
                                : null)
                .facilityLevel(
                        hospital != null
                                ? hospital.getFacilityLevel()
                                : null)
                .location(location)
                .build();
    }
}