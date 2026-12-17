package com.innovation.lombokprg.service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.innovation.lombokprg.dto.CareGapDto;
import com.innovation.lombokprg.dto.FacilityRecommendationDto;
import com.innovation.lombokprg.model.Appointment;
import com.innovation.lombokprg.model.FollowUp;
import com.innovation.lombokprg.model.HealthScreening;
import com.innovation.lombokprg.model.Patient;
import com.innovation.lombokprg.model.Referral;
import com.innovation.lombokprg.model.User;
import com.innovation.lombokprg.repository.AppointmentRepository;
import com.innovation.lombokprg.repository.FollowUpRepository;
import com.innovation.lombokprg.repository.HealthScreeningRepository;
import com.innovation.lombokprg.repository.PatientRepository;
import com.innovation.lombokprg.repository.ReferralRepository;

@Service
public class DashboardService {

    @Autowired
    private PatientAccessService patientAccessService;

    @Autowired
    private PatientRepository patientRepository;

    @Autowired
    private HealthScreeningRepository screeningRepository;

    @Autowired
    private ReferralRepository referralRepository;

    @Autowired
    private AppointmentRepository appointmentRepository;

    @Autowired
    private FollowUpRepository followUpRepository;

    @Autowired
    private CareGapService careGapService;

    @Autowired
    private FacilityRecommendationService facilityRecommendationService;

    @Autowired
    private CareJourneyService careJourneyService;

    public Map<String, Object> ashaDashboard(User asha) {
        List<Patient> citizens = patientAccessService.visiblePatients(asha);
        List<HealthScreening> screenings = screeningRepository.findByCreatedByIdOrderByScreeningDateDesc(asha.getId());
        long high = screenings.stream().filter(s -> "HIGH".equals(s.getRiskLevel())).count();
        long emergency = screenings.stream().filter(s -> "EMERGENCY".equals(s.getRiskLevel())).count();
        List<Referral> referrals = referralRepository.findByCreatedByIdOrderByReferralTimeDesc(asha.getId());
        long pendingReferrals = referrals.stream()
                .filter(r -> "CREATED".equals(r.getReferralStatus()) || "ACCEPTED".equals(r.getReferralStatus()))
                .count();
        List<FollowUp> followUps = followUpRepository.findByCreatedByIdOrderByDueDateDesc(asha.getId());
        long dueFollowUps = followUps.stream().filter(f -> "PENDING".equals(f.getStatus())).count();
        List<CareGapDto> gaps = careGapService.detect(asha);

        Map<String, Object> map = new HashMap<>();
        map.put("citizensAssisted", citizens.size());
        map.put("screeningsCompleted", screenings.size());
        map.put("highRiskCases", high);
        map.put("emergencyCases", emergency);
        map.put("pendingReferrals", pendingReferrals);
        map.put("upcomingAppointments", appointmentRepository.findAll().stream()
                .filter(a -> a.getPatient() != null && patientAccessService.canAccess(asha, a.getPatient())
                        && ("PENDING".equals(a.getStatus()) || "CONFIRMED".equals(a.getStatus())))
                .count());
        map.put("followUpsDue", dueFollowUps);
        map.put("careGaps", gaps.size());
        map.put("urgentGaps", gaps);
        map.put("citizens", citizens);
        return map;
    }

    public Map<String, Object> citizenDashboard(User citizen) {
        Patient patient = patientRepository.findByUser(citizen).orElse(null);
        Map<String, Object> map = new HashMap<>();
        map.put("patient", patient);
        if (patient == null) {
            return map;
        }
        List<HealthScreening> screenings = screeningRepository.findByPatientOrderByScreeningDateDesc(patient);
        HealthScreening latest = screenings.isEmpty() ? null : screenings.get(0);
        map.put("latestScreening", latest);
        map.put("currentRisk", latest != null ? latest.getRiskLevel() : null);
        map.put("recommendedAction", latest != null ? latest.getRecommendation() : null);
        map.put("recommendedFacility", latest != null ? latest.getRecommendedHospital() : null);
        if (latest != null) {
            List<FacilityRecommendationDto> recs = facilityRecommendationService.recommend(
                    patient, latest.getRiskLevel(), latest.getSymptoms());
            map.put("rankedFacilities", recs);
        }
        List<Appointment> appointments = appointmentRepository.findByPatientOrderByAppdateDesc(patient);
        map.put("upcomingAppointment", appointments.stream()
                .filter(a -> "PENDING".equals(a.getStatus()) || "CONFIRMED".equals(a.getStatus()))
                .findFirst().orElse(null));
        List<Referral> referrals = referralRepository.findByPatientOrderByReferralTimeDesc(patient);
        map.put("activeReferral", referrals.stream()
                .filter(r -> !"COMPLETED".equals(r.getReferralStatus()))
                .findFirst().orElse(null));
        List<FollowUp> followUps = followUpRepository.findByPatientOrderByDueDateDesc(patient);
        map.put("followUp", followUps.stream()
                .filter(f -> "PENDING".equals(f.getStatus()))
                .findFirst().orElse(null));
        map.put("careGaps", careGapService.detectForPatient(patient));
        map.put("careJourney", careJourneyService.timeline(patient.getId(), citizen));
        return map;
    }
}
