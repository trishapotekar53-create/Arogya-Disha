package com.innovation.lombokprg.controller;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import com.innovation.lombokprg.dto.*;
import com.innovation.lombokprg.model.*;
import com.innovation.lombokprg.repository.HealthScreeningRepository;
import com.innovation.lombokprg.repository.PatientRepository;
import com.innovation.lombokprg.service.*;

@RestController
@RequestMapping("/api/care")
public class CareController {

    @Autowired
    private CurrentUserService currentUserService;

    @Autowired
    private HealthScreeningService screeningService;

    @Autowired
    private FacilityRecommendationService recommendationService;

    @Autowired
    private PatientRepository patientRepository;

    @Autowired
    private HealthScreeningRepository healthScreeningRepository;

    @Autowired
    private CareCoordinationService coordinationService;

    @Autowired
    private CareJourneyService journeyService;

    @Autowired
    private CareGapService careGapService;

    @Autowired
    private PatientAccessService patientAccessService;


    // =========================================================
    // CREATE HEALTH SCREENING
    // =========================================================

    @PostMapping("/screenings")
    public HealthScreening createScreening(
            @RequestBody HealthScreeningRequest request) {

        return screeningService.create(
                request,
                currentUserService.requireUser()
        );
    }


    // =========================================================
    // GET CURRENT USER'S SCREENINGS
    // =========================================================

    @GetMapping("/screenings/me")
    public List<HealthScreening> myScreenings() {

        User currentUser =
                currentUserService.requireUser();

        Patient patient =
                patientRepository.findByUser(currentUser)
                        .orElse(null);

        if (patient == null) {
            return List.of();
        }

        return healthScreeningRepository
                .findByPatientOrderByScreeningDateDesc(patient);
    }


    // =========================================================
    // GET PATIENT SCREENINGS
    // =========================================================

    @GetMapping("/screenings/patient/{patientId}")
    public List<HealthScreening> patientScreenings(
            @PathVariable Long patientId) {

        User actor =
                currentUserService.requireUser();

        Patient patient =
                patientRepository.findById(patientId)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Patient not found"
                                ));

        patientAccessService.assertAccess(actor, patient);

        return screeningService.forPatient(patientId, actor);
    }


    // =========================================================
    // GET SINGLE SCREENING
    // =========================================================

    @GetMapping("/screenings/{id}")
    public HealthScreening screening(
            @PathVariable Long id) {

        return screeningService.get(
                id,
                currentUserService.requireUser()
        );
    }


    // =========================================================
    // FACILITY RECOMMENDATIONS
    // =========================================================

    @GetMapping("/recommendations/{patientId}")
    public List<FacilityRecommendationDto> recommend(
            @PathVariable Long patientId,
            @RequestParam(required = false) String riskLevel,
            @RequestParam(required = false) String requiredService) {

        User actor =
                currentUserService.requireUser();

        Patient patient =
                patientRepository.findById(patientId)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Patient not found"
                                ));

        patientAccessService.assertAccess(actor, patient);

        HealthScreening latest =
                coordinationService.latestScreening(patient);

        String risk =
                riskLevel != null
                        ? riskLevel
                        : latest != null
                            ? latest.getRiskLevel()
                            : "LOW";

        return recommendationService.recommend(
                patient,
                risk,
                requiredService
        );
    }


    // =========================================================
    // REFERRALS
    // =========================================================

    @PostMapping("/referrals")
    public Referral createReferral(
            @RequestBody ReferralCreateRequest request) {

        return coordinationService.createReferral(
                request,
                currentUserService.requireUser()
        );
    }


    @PutMapping("/referrals/{id}/status")
    public Referral updateReferralStatus(
            @PathVariable Long id,
            @RequestBody Map<String, String> body) {

        return coordinationService.updateReferralStatus(
                id,
                body.get("status"),
                currentUserService.requireUser()
        );
    }


    @GetMapping("/referrals")
    public List<Referral> referrals(
            @RequestParam(required = false) Long patientId) {

        return coordinationService.referralsFor(
                currentUserService.requireUser(),
                patientId
        );
    }


    // =========================================================
    // APPOINTMENTS
    // =========================================================

    @PostMapping("/appointments")
    public Appointment book(
            @RequestBody AppointmentBookRequest request) {

        return coordinationService.book(
                request,
                currentUserService.requireUser()
        );
    }


    @GetMapping("/appointments")
    public List<Appointment> appointments(
            @RequestParam(required = false) Long patientId) {

        return coordinationService.appointmentsFor(
                currentUserService.requireUser(),
                patientId
        );
    }


    // =========================================================
    // FOLLOW-UPS
    // =========================================================

    @PostMapping("/followups")
    public FollowUp createFollowUp(
            @RequestBody FollowUpRequest request) {

        return coordinationService.createFollowUp(
                request,
                currentUserService.requireUser()
        );
    }


    @PutMapping("/followups/{id}/status")
    public FollowUp updateFollowUpStatus(
            @PathVariable Long id,
            @RequestBody Map<String, String> body) {

        return coordinationService.updateFollowUpStatus(
                id,
                body.get("status"),
                currentUserService.requireUser()
        );
    }


    @GetMapping("/followups")
    public List<FollowUp> followUps(
            @RequestParam(required = false) Long patientId) {

        return coordinationService.followUpsFor(
                currentUserService.requireUser(),
                patientId
        );
    }


    // =========================================================
    // CARE JOURNEY
    // =========================================================

    @GetMapping("/journey/{patientId}")
    public List<CareJourneyEventDto> journey(
            @PathVariable Long patientId) {

        return journeyService.timeline(
                patientId,
                currentUserService.requireUser()
        );
    }


    // =========================================================
    // CARE GAPS
    // =========================================================

    @GetMapping("/gaps")
    public List<CareGapDto> gaps() {

        return careGapService.detect(
                currentUserService.requireUser()
        );
    }
}