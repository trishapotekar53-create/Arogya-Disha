package com.innovation.lombokprg.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.innovation.lombokprg.model.HealthScreening;
import com.innovation.lombokprg.model.Patient;

@Repository
public interface HealthScreeningRepository
        extends JpaRepository<HealthScreening, Long> {

    List<HealthScreening> findByPatientOrderByScreeningDateDesc(Patient patient);

    List<HealthScreening> findByCreatedByIdOrderByScreeningDateDesc(Long createdById);

    List<HealthScreening> findByRiskLevel(String riskLevel);

    long countByRiskLevel(String riskLevel);

    @Modifying
    @Transactional
    @Query("""
        UPDATE HealthScreening h
        SET h.recommendedHospital = NULL
        WHERE h.recommendedHospital.id = :hospitalId
        """)
    int clearRecommendedHospitalReference(
            @Param("hospitalId") Long hospitalId
    );
}