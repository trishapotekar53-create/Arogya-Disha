package com.innovation.lombokprg.repository;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.innovation.lombokprg.model.FollowUp;
import com.innovation.lombokprg.model.Patient;

@Repository
public interface FollowUpRepository extends JpaRepository<FollowUp, Long> {

    List<FollowUp> findByPatientOrderByDueDateDesc(Patient patient);

    List<FollowUp> findByCreatedByIdOrderByDueDateDesc(Long createdById);

    List<FollowUp> findByStatus(String status);

    List<FollowUp> findByStatusAndDueDateBefore(String status, LocalDate date);

    long countByStatus(String status);
}
