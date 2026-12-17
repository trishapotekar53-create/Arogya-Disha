package com.innovation.lombokprg.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.innovation.lombokprg.model.ScreeningRequest;
import com.innovation.lombokprg.model.User;

@Repository
public interface ScreeningRequestRepository
        extends JpaRepository<ScreeningRequest, Long> {

    // =========================================================
    // CITIZEN REQUESTS
    // =========================================================

    List<ScreeningRequest> findByCitizen(
            User citizen
    );

    List<ScreeningRequest> findByCitizenOrderByRequestedAtDesc(
            User citizen
    );


    // =========================================================
    // ASHA REQUESTS
    // =========================================================

    List<ScreeningRequest> findByAsha(
            User asha
    );

    List<ScreeningRequest> findByAshaOrderByIdDesc(
            User asha
    );


    // =========================================================
    // REQUESTS BY STATUS
    // =========================================================

    List<ScreeningRequest> findByStatusOrderByRequestedAtAsc(
            String status
    );

    List<ScreeningRequest> findByStatusOrderByIdAsc(
            String status
    );


    // =========================================================
    // CITIZEN + MULTIPLE STATUSES
    // =========================================================

    List<ScreeningRequest> findByCitizenAndStatusIn(
            User citizen,
            List<String> statuses
    );
}