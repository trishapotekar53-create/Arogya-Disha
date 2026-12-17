package com.innovation.lombokprg.service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.innovation.lombokprg.dto.FacilityRecommendationDto;
import com.innovation.lombokprg.dto.HealthScreeningRequest;
import com.innovation.lombokprg.dto.RiskPredictionResult;
import com.innovation.lombokprg.exception.ResourceNotFoundException;
import com.innovation.lombokprg.model.CareStatus;
import com.innovation.lombokprg.model.HealthScreening;
import com.innovation.lombokprg.model.Patient;
import com.innovation.lombokprg.model.User;
import com.innovation.lombokprg.repository.HealthScreeningRepository;
import com.innovation.lombokprg.repository.PatientRepository;

@Service
public class HealthScreeningService {

    @Autowired
    private HealthScreeningRepository screeningRepository;

    @Autowired
    private PatientRepository patientRepository;

    @Autowired
    private RiskPredictionService riskPredictionService;

    @Autowired
    private FacilityRecommendationService facilityRecommendationService;

    @Autowired
    private PatientAccessService patientAccessService;

    @Autowired
    private NotificationService notificationService;

    // ============================================================
    // CREATE HEALTH SCREENING + AI RISK ASSESSMENT
    // ============================================================
    public HealthScreening create(
            HealthScreeningRequest request,
            User actor) {

        if (request == null) {
            throw new IllegalArgumentException(
                    "Screening request cannot be null");
        }

        if (request.getPatientId() == null) {
            throw new IllegalArgumentException(
                    "Patient ID is required");
        }

        if (actor == null) {
            throw new IllegalArgumentException(
                    "Current user is required");
        }

        // --------------------------------------------------------
        // 1. Find patient
        // --------------------------------------------------------
        Patient patient = patientRepository
                .findById(request.getPatientId())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Patient not found"));

        // --------------------------------------------------------
        // 2. ASHA is performing the assisted screening.
        //
        // Make sure this patient is associated with the current
        // ASHA before checking access.
        // --------------------------------------------------------
        if ("ASHA".equalsIgnoreCase(actor.getRole())) {

            patient.setAssignedAsha(actor);

            if (patient.getCreatedBy() == null) {
                patient.setCreatedBy(actor);
            }

            patientRepository.save(patient);
        }

        // --------------------------------------------------------
        // 3. Verify access
        // --------------------------------------------------------
        patientAccessService.assertAccess(actor, patient);

        // --------------------------------------------------------
        // 4. Send screening data to AI/ML service
        // --------------------------------------------------------
        RiskPredictionResult prediction =
                riskPredictionService.predict(request);

        if (prediction == null) {
            throw new RuntimeException(
                    "AI risk prediction could not be generated");
        }

        // --------------------------------------------------------
        // 5. Create HealthScreening record
        // --------------------------------------------------------
        HealthScreening screening =
                new HealthScreening();

        screening.setPatient(patient);

        screening.setAge(
                request.getAge() != null
                        ? request.getAge()
                        : patient.getAge());

        screening.setGender(
                request.getGender() != null
                        ? request.getGender()
                        : patient.getGender());

        screening.setTemperature(
                request.getTemperature());

        screening.setSystolicBp(
                request.getSystolicBp());

        screening.setDiastolicBp(
                request.getDiastolicBp());

        screening.setSymptoms(
                request.getSymptoms());

        screening.setSymptomDurationHours(
                request.getSymptomDurationHours());

        screening.setBreathingDifficulty(
                Boolean.TRUE.equals(
                        request.getBreathingDifficulty()));

        screening.setChestPain(
                Boolean.TRUE.equals(
                        request.getChestPain()));

        screening.setSevereWeakness(
                Boolean.TRUE.equals(
                        request.getSevereWeakness()));

        screening.setHighFever(
                Boolean.TRUE.equals(
                        request.getHighFever()));

        screening.setPregnancyRelatedConcern(
                Boolean.TRUE.equals(
                        request.getPregnancyRelatedConcern()));

        screening.setOtherWarningSigns(
                request.getOtherWarningSigns());

        screening.setScreeningDate(
                LocalDateTime.now());

        screening.setCreatedBy(actor);

        // --------------------------------------------------------
        // 6. Save AI prediction
        // --------------------------------------------------------
        screening.setRiskScore(
                prediction.getRiskScore());

        screening.setRiskLevel(
                prediction.getRiskLevel());

        screening.setRecommendation(
                prediction.getRecommendation());

        if (prediction.getContributingFactors() != null) {
            screening.setContributingFactors(
                    String.join(
                            " | ",
                            prediction.getContributingFactors()));
        }

        screening.setPredictionSource(
                prediction.getSource());

        // --------------------------------------------------------
        // 7. Smart facility recommendation
        // --------------------------------------------------------
        List<FacilityRecommendationDto> recommendations =
                facilityRecommendationService.recommend(
                        patient,
                        prediction.getRiskLevel(),
                        request.getRequiredService());

        if (recommendations != null
                && !recommendations.isEmpty()) {

            screening.setRecommendedHospital(
                    recommendations
                            .get(0)
                            .getFacility());
        }

        // --------------------------------------------------------
        // 8. Save complete screening
        // --------------------------------------------------------
        HealthScreening saved =
                screeningRepository.save(screening);

        // --------------------------------------------------------
        // 9. Notify for HIGH / EMERGENCY risk
        // --------------------------------------------------------
        if (CareStatus.RISK_HIGH.equals(
                    saved.getRiskLevel())
                ||
                CareStatus.RISK_EMERGENCY.equals(
                    saved.getRiskLevel())) {

            String title;

            if (CareStatus.RISK_EMERGENCY.equals(
                    saved.getRiskLevel())) {

                title = "Emergency recommendation";

            } else {

                title = "High-risk screening";
            }

            String message =
                    patient.getPatientName()
                    + " is "
                    + saved.getRiskLevel()
                    + ". "
                    + saved.getRecommendation();

            // Notify assigned ASHA
            if (patient.getAssignedAsha() != null) {

                notificationService.notifyUser(
                        patient.getAssignedAsha(),
                        title,
                        message,
                        saved.getRiskLevel(),
                        patient.getId());
            }

            // Notify patient
            if (patient.getUser() != null) {

                notificationService.notifyUser(
                        patient.getUser(),
                        title,
                        message,
                        saved.getRiskLevel(),
                        patient.getId());
            }
        }

        return saved;
    }

    // ============================================================
    // GET SCREENINGS FOR PATIENT
    // ============================================================
    public List<HealthScreening> forPatient(
            Long patientId,
            User actor) {

        Patient patient =
                patientRepository
                        .findById(patientId)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Patient not found"));

        patientAccessService.assertAccess(
                actor,
                patient);

        return screeningRepository
                .findByPatientOrderByScreeningDateDesc(
                        patient);
    }

    // ============================================================
    // GET SINGLE SCREENING
    // ============================================================
    public HealthScreening get(
            Long id,
            User actor) {

        HealthScreening screening =
                screeningRepository
                        .findById(id)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Screening not found"));

        patientAccessService.assertAccess(
                actor,
                screening.getPatient());

        return screening;
    }
}