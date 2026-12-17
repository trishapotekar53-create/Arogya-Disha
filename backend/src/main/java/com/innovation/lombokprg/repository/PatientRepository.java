package com.innovation.lombokprg.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.innovation.lombokprg.model.Patient;
import com.innovation.lombokprg.model.User;

@Repository
public interface PatientRepository extends JpaRepository<Patient, Long> {

    Optional<Patient> findByUser(User user);

    Optional<Patient> findByUserId(Long userId);

    List<Patient> findByAssignedAsha(User asha);

    List<Patient> findByCreatedBy(User createdBy);

    List<Patient> findByAssignedAshaOrCreatedBy(
            User assignedAsha,
            User createdBy
    );

    List<Patient> findByPatientNameContainingIgnoreCase(String name);

    List<Patient> findByHospital_IdOrderByAdmissionDateDesc(Long hospitalId);

    @Modifying
    @Transactional
    @Query("UPDATE Patient p SET p.hospital = NULL WHERE p.hospital.id = :hospitalId")
    int clearHospitalReference(@Param("hospitalId") Long hospitalId);
}