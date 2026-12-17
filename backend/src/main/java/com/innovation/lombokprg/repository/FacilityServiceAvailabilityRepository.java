package com.innovation.lombokprg.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.innovation.lombokprg.model.FacilityServiceAvailability;

@Repository
public interface FacilityServiceAvailabilityRepository
        extends JpaRepository<FacilityServiceAvailability, Long> {

    List<FacilityServiceAvailability>
        findByHospital_IdOrderByServiceNameAsc(Long hospitalId);

    Optional<FacilityServiceAvailability>
        findByHospital_IdAndServiceCodeIgnoreCase(
            Long hospitalId,
            String serviceCode
        );
}