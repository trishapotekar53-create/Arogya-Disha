package com.innovation.lombokprg.controller;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import com.innovation.lombokprg.dto.FacilityServiceAvailabilityDto;
import com.innovation.lombokprg.model.FacilityServiceAvailability;
import com.innovation.lombokprg.model.Hospital;
import com.innovation.lombokprg.model.User;
import com.innovation.lombokprg.repository.FacilityServiceAvailabilityRepository;
import com.innovation.lombokprg.repository.HospitalRepository;
import com.innovation.lombokprg.service.CurrentUserService;

@RestController
@RequestMapping("/api")
public class FacilityAvailabilityController {

    private final CurrentUserService currentUserService;
    private final HospitalRepository hospitalRepository;
    private final FacilityServiceAvailabilityRepository availabilityRepository;

    private static final Map<String, String> SERVICE_NAMES = Map.of(
        "GENERAL_OPD", "General OPD",
        "MATERNAL_CHILD", "Maternal and Child Health",
        "PHARMACY", "Pharmacy",
        "LAB_DIAGNOSTICS", "Laboratory and Diagnostics",
        "IMAGING", "Imaging and X-ray",
        "EMERGENCY", "Emergency Service",
        "VACCINATION", "Vaccination",
        "DENTAL", "Dental",
        "SURGERY", "Surgery",
        "OTHER", "Other"
    );

    public FacilityAvailabilityController(
            CurrentUserService currentUserService,
            HospitalRepository hospitalRepository,
            FacilityServiceAvailabilityRepository availabilityRepository) {

        this.currentUserService = currentUserService;
        this.hospitalRepository = hospitalRepository;
        this.availabilityRepository = availabilityRepository;
    }

    // Facility staff can view services for their own assigned hospital.
    @GetMapping("/facility-staff/availability")
    @PreAuthorize("hasRole('FACILITY_STAFF')")
    @Transactional(readOnly = true)
    public List<FacilityServiceAvailabilityDto> getMyAvailability() {

        User staff = requireAssignedStaff();

        return availabilityRepository
            .findByHospital_IdOrderByServiceNameAsc(
                staff.getAssignedHospital().getId()
            )
            .stream()
            .map(this::toDto)
            .toList();
    }

    // Create or update the status of one service at the assigned hospital.
    @PutMapping("/facility-staff/availability")
    @PreAuthorize("hasRole('FACILITY_STAFF')")
    @Transactional
    public FacilityServiceAvailabilityDto saveAvailability(
            @Valid @RequestBody FacilityServiceAvailabilityDto request) {

        User staff = requireAssignedStaff();

        String code = request.getServiceCode()
            .trim()
            .toUpperCase(Locale.ROOT);

        String status = request.getAvailabilityStatus()
            .trim()
            .toUpperCase(Locale.ROOT);

        if (request.getTotalDoctors() != null
                && request.getAvailableDoctors() != null
                && request.getAvailableDoctors()
                    > request.getTotalDoctors()) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Available doctors cannot exceed total doctors."
            );
        }

        Hospital hospital = staff.getAssignedHospital();

        FacilityServiceAvailability record =
            availabilityRepository
                .findByHospital_IdAndServiceCodeIgnoreCase(
                    hospital.getId(),
                    code
                )
                .orElseGet(FacilityServiceAvailability::new);

        record.setHospital(hospital);
        record.setServiceCode(code);
        record.setServiceName(
            "OTHER".equals(code)
                ? request.getServiceName().trim()
                : SERVICE_NAMES.get(code)
        );

        record.setAvailabilityStatus(status);
        record.setTotalDoctors(request.getTotalDoctors());
        record.setAvailableDoctors(request.getAvailableDoctors());
        record.setPatientsWaiting(request.getPatientsWaiting());
        record.setEstimatedWaitMinutes(request.getEstimatedWaitMinutes());
        record.setAvailableAppointmentSlots(
            request.getAvailableAppointmentSlots()
        );
        record.setPatientDemandIndex(request.getPatientDemandIndex());
        record.setStaffWorkloadPercent(request.getStaffWorkloadPercent());
        record.setMedicineStockPercent(request.getMedicineStockPercent());
        record.setDiagnosticAvailabilityPercent(
            request.getDiagnosticAvailabilityPercent()
        );
        record.setEquipmentAvailabilityPercent(
            request.getEquipmentAvailabilityPercent()
        );
        record.setEquipmentDowntimeHours(
            request.getEquipmentDowntimeHours()
        );
        record.setServiceCapacityPercent(
            request.getServiceCapacityPercent()
        );
        record.setOperationalNotes(request.getOperationalNotes());

        // These fields are set by the server to create an audit trail.
        record.setDataSource("FACILITY_STAFF_MANUAL");
        record.setUpdatedBy(staff);

        FacilityServiceAvailability saved =
            availabilityRepository.save(record);

        return toDto(saved);
    }

    // ASHA can read a facility's reported services.
    // Facility staff may read only their own assigned hospital.
    @GetMapping("/facilities/{hospitalId}/availability")
    @PreAuthorize("hasAnyRole('ASHA', 'ADMIN', 'FACILITY_STAFF')")
    @Transactional(readOnly = true)
    public List<FacilityServiceAvailabilityDto> getFacilityAvailability(
            @PathVariable Long hospitalId) {

        User actor = currentUserService.requireUser();

        if ("FACILITY_STAFF".equalsIgnoreCase(actor.getRole())) {
            if (actor.getAssignedHospital() == null
                    || !hospitalId.equals(
                        actor.getAssignedHospital().getId())) {

                throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You may only access your assigned facility."
                );
            }
        } else if (!"ASHA".equalsIgnoreCase(actor.getRole())
                && !"ADMIN".equalsIgnoreCase(actor.getRole())) {

            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "You are not permitted to view facility availability."
            );
        }

        if (!hospitalRepository.existsById(hospitalId)) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Facility not found."
            );
        }

        return availabilityRepository
            .findByHospital_IdOrderByServiceNameAsc(hospitalId)
            .stream()
            .map(this::toDto)
            .toList();
    }

    private User requireAssignedStaff() {

        User staff = currentUserService.requireUser();

        if (staff.getAssignedHospital() == null
                || staff.getAssignedHospital().getId() == null) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "No facility is assigned to this staff account."
            );
        }

        return staff;
    }

    private FacilityServiceAvailabilityDto toDto(
            FacilityServiceAvailability record) {

        FacilityServiceAvailabilityDto dto =
            new FacilityServiceAvailabilityDto();

        Hospital hospital = record.getHospital();

        dto.setId(record.getId());
        dto.setFacilityId(hospital.getId());
        dto.setFacilityName(hospital.getHospitalName());

        dto.setServiceCode(record.getServiceCode());
        dto.setServiceName(record.getServiceName());
        dto.setAvailabilityStatus(record.getAvailabilityStatus());

        dto.setTotalDoctors(record.getTotalDoctors());
        dto.setAvailableDoctors(record.getAvailableDoctors());
        dto.setPatientsWaiting(record.getPatientsWaiting());
        dto.setEstimatedWaitMinutes(record.getEstimatedWaitMinutes());
        dto.setAvailableAppointmentSlots(
            record.getAvailableAppointmentSlots()
        );

        dto.setPatientDemandIndex(record.getPatientDemandIndex());
        dto.setStaffWorkloadPercent(record.getStaffWorkloadPercent());
        dto.setMedicineStockPercent(record.getMedicineStockPercent());
        dto.setDiagnosticAvailabilityPercent(
            record.getDiagnosticAvailabilityPercent()
        );
        dto.setEquipmentAvailabilityPercent(
            record.getEquipmentAvailabilityPercent()
        );
        dto.setEquipmentDowntimeHours(
            record.getEquipmentDowntimeHours()
        );
        dto.setServiceCapacityPercent(
            record.getServiceCapacityPercent()
        );

        dto.setOperationalNotes(record.getOperationalNotes());
        dto.setDataSource(record.getDataSource());
        dto.setLastUpdated(record.getLastUpdated());

        if (record.getUpdatedBy() != null) {
            dto.setUpdatedByUsername(
                record.getUpdatedBy().getUsername()
            );
        }

        return dto;
    }
}