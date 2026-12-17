package com.innovation.lombokprg.service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.innovation.lombokprg.model.HospitalResource;
import com.innovation.lombokprg.repository.HospitalResourceRepository;

@Service
@Transactional
public class HospitalResourceServiceImpl implements HospitalResourceService {

    @Autowired
    private HospitalResourceRepository resourceRepo;

    @Override
    public HospitalResource insert(HospitalResource resource) {

        validateOperationalData(resource);

        resource.setLastUpdated(LocalDateTime.now());

        return resourceRepo.save(resource);
    }

    @Override
    @Transactional(readOnly = true)
    public List<HospitalResource> getAll() {
        return resourceRepo.findAll();
    }

    @Override
    @Transactional(readOnly = true)
    public HospitalResource search(Long id) {
        return resourceRepo.findById(id).orElse(null);
    }

    @Override
    public HospitalResource update(HospitalResource resource) {

        validateOperationalData(resource);

        HospitalResource existing = resourceRepo
                .findById(resource.getId())
                .orElse(null);

        if (existing == null) {
            return null;
        }

        /*
         * Hospital relationship
         */
        if (resource.getHospital() != null) {
            existing.setHospital(resource.getHospital());
        }

        /*
         * Existing resource fields
         */
        existing.setTotalBeds(resource.getTotalBeds());
        existing.setAvailableBeds(resource.getAvailableBeds());
        existing.setTotalICUBeds(resource.getTotalICUBeds());
        existing.setAvailableICUBeds(resource.getAvailableICUBeds());
        existing.setOxygenCylinders(resource.getOxygenCylinders());
        existing.setAmbulances(resource.getAmbulances());
        existing.setBloodUnits(resource.getBloodUnits());
        existing.setAvailableDoctors(resource.getAvailableDoctors());

        /*
         * Arogya Disha operational factors
         */
        existing.setPatientDemand(resource.getPatientDemand());
        existing.setStaffWorkload(resource.getStaffWorkload());
        existing.setMedicineStock(resource.getMedicineStock());
        existing.setDiagnosticAvailability(
                resource.getDiagnosticAvailability()
        );
        existing.setEquipmentAvailability(
                resource.getEquipmentAvailability()
        );
        existing.setEquipmentDowntime(
                resource.getEquipmentDowntime()
        );
        existing.setServiceCapacity(
                resource.getServiceCapacity()
        );

        /*
         * Additional information
         */
        existing.setOperationalNotes(resource.getOperationalNotes());
        existing.setLastUpdated(LocalDateTime.now());

        return resourceRepo.save(existing);
    }

    @Override
    public void delete(Long id) {

        if (!resourceRepo.existsById(id)) {
            throw new RuntimeException(
                    "Operational resource record not found with id: " + id
            );
        }

        resourceRepo.deleteById(id);
    }

    /*
     * Basic validation for Arogya Disha operational values.
     */
    private void validateOperationalData(HospitalResource resource) {

        if (resource == null) {
            throw new IllegalArgumentException(
                    "Operational resource data cannot be null"
            );
        }

        validateRange("patientDemand", resource.getPatientDemand());
        validateRange("staffWorkload", resource.getStaffWorkload());
        validateRange("medicineStock", resource.getMedicineStock());
        validateRange(
                "diagnosticAvailability",
                resource.getDiagnosticAvailability()
        );
        validateRange(
                "equipmentAvailability",
                resource.getEquipmentAvailability()
        );
        validateRange(
                "equipmentDowntime",
                resource.getEquipmentDowntime()
        );
        validateRange("serviceCapacity", resource.getServiceCapacity());

        if (resource.getAvailableBeds() > resource.getTotalBeds()) {
            throw new IllegalArgumentException(
                    "Available beds cannot exceed total beds"
            );
        }

        if (resource.getAvailableICUBeds() > resource.getTotalICUBeds()) {
            throw new IllegalArgumentException(
                    "Available ICU beds cannot exceed total ICU beds"
            );
        }
    }

    private void validateRange(String fieldName, int value) {

        if (value < 0 || value > 100) {
            throw new IllegalArgumentException(
                    fieldName + " must be between 0 and 100"
            );
        }
    }
}