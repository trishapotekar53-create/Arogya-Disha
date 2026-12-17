package com.innovation.lombokprg.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.innovation.lombokprg.model.Patient;
import com.innovation.lombokprg.model.Referral;

@Repository
public interface ReferralRepository extends JpaRepository<Referral, Long> {

    List<Referral> findByPatientOrderByReferralTimeDesc(Patient patient);

    List<Referral> findByCreatedByIdOrderByReferralTimeDesc(Long createdById);

    List<Referral> findByReferralStatus(String referralStatus);

    long countByReferralStatus(String referralStatus);

    List<Referral> findByToHospital_IdOrderByReferralTimeDesc(Long hospitalId);

    List<Referral> findByFromHospital_IdOrderByReferralTimeDesc(Long hospitalId);

    @Modifying
    @Transactional
    @Query("""
        UPDATE Referral r
        SET r.fromHospital = NULL
        WHERE r.fromHospital.id = :hospitalId
        """)
    int clearFromHospitalReference(@Param("hospitalId") Long hospitalId);

    @Modifying
    @Transactional
    @Query("""
        UPDATE Referral r
        SET r.toHospital = NULL
        WHERE r.toHospital.id = :hospitalId
        """)
    int clearToHospitalReference(@Param("hospitalId") Long hospitalId);
}