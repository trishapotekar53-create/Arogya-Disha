package com.innovation.lombokprg.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.innovation.lombokprg.dto.CareGapDto;
import com.innovation.lombokprg.model.Appointment;
import com.innovation.lombokprg.model.CareStatus;
import com.innovation.lombokprg.model.FollowUp;
import com.innovation.lombokprg.model.HealthScreening;
import com.innovation.lombokprg.model.Patient;
import com.innovation.lombokprg.model.Referral;
import com.innovation.lombokprg.model.User;
import com.innovation.lombokprg.repository.AppointmentRepository;
import com.innovation.lombokprg.repository.FollowUpRepository;
import com.innovation.lombokprg.repository.HealthScreeningRepository;
import com.innovation.lombokprg.repository.ReferralRepository;

@Service
public class CareGapService {

    @Autowired
    private HealthScreeningRepository screeningRepository;

    @Autowired
    private AppointmentRepository appointmentRepository;

    @Autowired
    private ReferralRepository referralRepository;

    @Autowired
    private FollowUpRepository followUpRepository;

    @Autowired
    private PatientAccessService patientAccessService;

    public List<CareGapDto> detect(User actor) {
        List<CareGapDto> gaps = new ArrayList<>();
        for (Patient patient : patientAccessService.visiblePatients(actor)) {
            gaps.addAll(detectForPatient(patient));
        }
        return gaps;
    }

    public List<CareGapDto> detectForPatient(Patient patient) {
        List<CareGapDto> gaps = new ArrayList<>();
        List<HealthScreening> screenings = screeningRepository.findByPatientOrderByScreeningDateDesc(patient);
        HealthScreening latest = screenings.isEmpty() ? null : screenings.get(0);
        List<Appointment> appointments = appointmentRepository.findByPatientOrderByAppdateDesc(patient);
        boolean hasOpenAppointment = appointments.stream()
                .anyMatch(a -> {
                    String s = CareStatus.normalizeAppointment(a.getStatus());
                    return CareStatus.APPT_PENDING.equals(s) || CareStatus.APPT_CONFIRMED.equals(s);
                });

        if (latest != null && (CareStatus.RISK_HIGH.equals(latest.getRiskLevel())
                || CareStatus.RISK_EMERGENCY.equals(latest.getRiskLevel())) && !hasOpenAppointment) {
            gaps.add(gap(patient, "NO_APPOINTMENT",
                    "High-risk patient has no confirmed appointment.",
                    latest.getRiskLevel(), latest.getRiskLevel()));
        }

        List<Referral> referrals = referralRepository.findByPatientOrderByReferralTimeDesc(patient);
        for (Referral referral : referrals) {
            String status = CareStatus.normalizeReferral(referral.getReferralStatus());
            if (CareStatus.REF_CREATED.equals(status) || CareStatus.REF_ACCEPTED.equals(status)) {
                long hours = ChronoUnit.HOURS.between(referral.getReferralTime(), LocalDateTime.now());
                if (hours >= 24 && !hasOpenAppointment) {
                    gaps.add(gap(patient, "REFERRAL_NO_APPOINTMENT",
                            "Referral created with no appointment after 24 hours.",
                            "HIGH", latest != null ? latest.getRiskLevel() : null));
                }
            }
            if (CareStatus.REF_CREATED.equals(status)) {
                gaps.add(gap(patient, "REFERRAL_PENDING",
                        "Referral awaiting acceptance.",
                        "MEDIUM", latest != null ? latest.getRiskLevel() : null));
            }
            if (CareStatus.REF_ACCEPTED.equals(status)
                    || CareStatus.REF_PATIENT_ARRIVED.equals(status)
                    || CareStatus.REF_CONSULTATION_COMPLETED.equals(status)
                    || CareStatus.REF_FOLLOW_UP_REQUIRED.equals(status)) {
                gaps.add(gap(patient, "REFERRAL_STUCK",
                        "Referral stuck at " + status + ".",
                        "MEDIUM", latest != null ? latest.getRiskLevel() : null));
            }
        }

        List<FollowUp> followUps = followUpRepository.findByPatientOrderByDueDateDesc(patient);
        for (FollowUp followUp : followUps) {
            if (CareStatus.FOLLOW_PENDING.equals(followUp.getStatus())
                    && followUp.getDueDate() != null
                    && followUp.getDueDate().isBefore(LocalDate.now())) {
                long days = ChronoUnit.DAYS.between(followUp.getDueDate(), LocalDate.now());
                gaps.add(gap(patient, "FOLLOW_UP_OVERDUE",
                        "Follow-up overdue by " + days + " day" + (days == 1 ? "" : "s") + ".",
                        "HIGH", latest != null ? latest.getRiskLevel() : null));
            }
        }

        return distinct(gaps);
    }

    private CareGapDto gap(Patient patient, String category, String message, String severity, String risk) {
        CareGapDto dto = new CareGapDto();
        dto.setPatientId(patient.getId());
        dto.setPatientName(patient.getPatientName());
        dto.setCategory(category);
        dto.setMessage(message);
        dto.setSeverity(severity);
        dto.setRiskLevel(risk);
        return dto;
    }

    private List<CareGapDto> distinct(List<CareGapDto> gaps) {
        Set<String> seen = new HashSet<>();
        List<CareGapDto> out = new ArrayList<>();
        for (CareGapDto gap : gaps) {
            String key = gap.getPatientId() + gap.getCategory() + gap.getMessage();
            if (seen.add(key)) {
                out.add(gap);
            }
        }
        return out;
    }
}
