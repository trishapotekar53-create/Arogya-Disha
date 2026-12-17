package com.innovation.lombokprg.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.innovation.lombokprg.model.Appointment;
import com.innovation.lombokprg.model.Patient;

@Repository
public interface AppointmentRepository
        extends JpaRepository<Appointment, Long> {

    // Find appointments by username
    List<Appointment> findAllByUsername(String username);

    // Find appointments for a patient, newest first
    List<Appointment> findByPatientOrderByAppdateDesc(Patient patient);

    // Find appointments for a citizen
    List<Appointment> findByCitizenIdOrderByAppdateDesc(Long citizenId);

    // Find appointments by status
    List<Appointment> findByStatus(String status);

    // Count appointments by status
    long countByStatus(String status);

    // Find appointments at a particular hospital, newest first
    List<Appointment> findByHospital_IdOrderByAppdateDesc(Long hospitalId);

    // Clear hospital references before a hospital is removed
    @Modifying
    @Transactional
    @Query(
        "UPDATE Appointment a " +
        "SET a.hospital = NULL " +
        "WHERE a.hospital.id = :hospitalId"
    )
    int clearHospitalReference(@Param("hospitalId") Long hospitalId);
}