package com.innovation.lombokprg.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.innovation.lombokprg.model.Hospital;
import com.innovation.lombokprg.model.HospitalResource;

@Repository
public interface HospitalResourceRepository extends JpaRepository<HospitalResource, Long> {

    Optional<HospitalResource> findByHospital(Hospital hospital);

}