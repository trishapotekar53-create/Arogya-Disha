package com.innovation.lombokprg.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.innovation.lombokprg.dto.CareJourneyEventDto;
import com.innovation.lombokprg.exception.ResourceNotFoundException;
import com.innovation.lombokprg.model.Appointment;
import com.innovation.lombokprg.model.CareStatus;
import com.innovation.lombokprg.model.FollowUp;
import com.innovation.lombokprg.model.HealthScreening;
import com.innovation.lombokprg.model.Patient;
import com.innovation.lombokprg.model.Referral;
import com.innovation.lombokprg.model.ScreeningRequest;
import com.innovation.lombokprg.model.User;
import com.innovation.lombokprg.repository.AppointmentRepository;
import com.innovation.lombokprg.repository.FollowUpRepository;
import com.innovation.lombokprg.repository.HealthScreeningRepository;
import com.innovation.lombokprg.repository.PatientRepository;
import com.innovation.lombokprg.repository.ReferralRepository;
import com.innovation.lombokprg.repository.ScreeningRequestRepository;

@Service
public class CareJourneyService {

    @Autowired
    private PatientRepository patientRepository;

    @Autowired
    private ScreeningRequestRepository screeningRequestRepository;

    @Autowired
    private HealthScreeningRepository screeningRepository;

    @Autowired
    private ReferralRepository referralRepository;

    @Autowired
    private AppointmentRepository appointmentRepository;

    @Autowired
    private FollowUpRepository followUpRepository;

    @Autowired
    private PatientAccessService patientAccessService;


    // =========================================================
    // MAIN JOURNEY
    // =========================================================

    public List<CareJourneyEventDto> timeline(
            Long patientId,
            User actor) {

        Patient patient = patientRepository.findById(patientId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Patient not found"));

        patientAccessService.assertAccess(
                actor,
                patient);

        List<CareJourneyEventDto> events =
                new ArrayList<>();


        // =====================================================
        // 1. PATIENT REGISTRATION
        // =====================================================

        LocalDateTime registrationTime =
                patient.getAdmissionDate();

        events.add(
                event(
                        "Patient Registered",
                        registrationTime,
                        "DONE",
                        null,
                        "Patient record created in MahaCare."
                )
        );


        // =====================================================
        // 2. SCREENING REQUESTS
        // =====================================================

        User citizen = patient.getUser();

        if (citizen != null) {

            List<ScreeningRequest> requests =
                    screeningRequestRepository
                            .findByCitizenOrderByRequestedAtDesc(
                                    citizen);

            for (ScreeningRequest request : requests) {

                String requestStatus =
                        request.getStatus();

                if (request.getRequestedAt() != null) {

                    events.add(
                            event(
                                    "Screening Requested",
                                    request.getRequestedAt(),
                                    requestStatus,
                                    request.getAsha() != null
                                            ? request.getAsha().getFullName()
                                            : null,
                                    "Status: "
                                            + requestStatus
                            )
                    );
                }


                // ASHA ACCEPTED
                if (request.getAcceptedAt() != null) {

                    events.add(
                            event(
                                    "ASHA Assigned",
                                    request.getAcceptedAt(),
                                    "DONE",
                                    request.getAsha() != null
                                            ? request.getAsha().getFullName()
                                            : null,
                                    "An ASHA worker accepted the screening request."
                            )
                    );
                }


                // SCREENING STARTED
                if (request.getStartedAt() != null) {

                    events.add(
                            event(
                                    "Screening In Progress",
                                    request.getStartedAt(),
                                    "IN_PROGRESS",
                                    request.getAsha() != null
                                            ? request.getAsha().getFullName()
                                            : null,
                                    "ASHA-assisted screening is in progress."
                            )
                    );
                }


                // SCREENING COMPLETED
                if (request.getCompletedAt() != null) {

                    events.add(
                            event(
                                    "Screening Completed",
                                    request.getCompletedAt(),
                                    "COMPLETED",
                                    request.getAsha() != null
                                            ? request.getAsha().getFullName()
                                            : null,
                                    "ASHA-assisted screening was completed."
                            )
                    );
                }
            }
        }


        // =====================================================
        // 3. HEALTH SCREENING + AI ASSESSMENT
        // =====================================================

        List<HealthScreening> screenings =
                screeningRepository
                        .findByPatientOrderByScreeningDateDesc(
                                patient);

        for (HealthScreening screening : screenings) {

            LocalDateTime screeningTime =
                    screening.getScreeningDate();


            // SCREENING
            events.add(
                    event(
                            "Health Screening",
                            screeningTime,
                            "COMPLETED",
                            null,
                            screening.getSymptoms()
                    )
            );


            // AI RISK ASSESSMENT
            String risk =
                    screening.getRiskLevel();

            String predictionSource =
                    screening.getPredictionSource();

            String riskNotes =
                    "Risk level: "
                            + (risk != null
                                    ? risk
                                    : "UNKNOWN");

            if (predictionSource != null
                    && !predictionSource.isBlank()) {

                riskNotes +=
                        ". Prediction source: "
                                + predictionSource;
            }

            if (screening.getRecommendation() != null) {

                riskNotes +=
                        ". "
                                + screening.getRecommendation();
            }

            events.add(
                    event(
                            "AI Risk Assessment",
                            screeningTime,
                            risk != null
                                    ? risk
                                    : "COMPLETED",
                            null,
                            riskNotes
                    )
            );


            // FACILITY RECOMMENDATION
            if (screening.getRecommendedHospital()
                    != null) {

                String facility =
                        screening
                                .getRecommendedHospital()
                                .getHospitalName();

                events.add(
                        event(
                                "Smart Facility Recommended",
                                screeningTime,
                                "COMPLETED",
                                facility,
                                "Facility recommended using the patient's risk and healthcare requirements."
                        )
                );
            }
        }


        // =====================================================
        // 4. REFERRALS
        // =====================================================

        List<Referral> referrals =
                referralRepository
                        .findByPatientOrderByReferralTimeDesc(
                                patient);

        for (Referral referral : referrals) {

            String status =
                    CareStatus.normalizeReferral(
                            referral.getReferralStatus());

            String facility =
                    referral.getToHospital() != null
                            ? referral.getToHospital()
                                    .getHospitalName()
                            : null;


            // REFERRAL CREATED
            events.add(
                    event(
                            "Referral Created",
                            referral.getReferralTime(),
                            status,
                            facility,
                            referral.getReason()
                    )
            );


            // REFERRAL ACCEPTED
            if (isAtLeast(
                    status,
                    CareStatus.REF_ACCEPTED)) {

                events.add(
                        event(
                                "Referral Accepted",
                                referral.getStatusUpdatedAt(),
                                "DONE",
                                facility,
                                "Receiving facility accepted the referral."
                        )
                );
            }


            // APPOINTMENT BOOKED THROUGH REFERRAL
            if (isAtLeast(
                    status,
                    CareStatus.REF_APPOINTMENT_BOOKED)) {

                events.add(
                        event(
                                "Appointment Booked",
                                referral.getStatusUpdatedAt(),
                                "DONE",
                                facility,
                                "Appointment was booked for the referred patient."
                        )
                );
            }


            // PATIENT ARRIVED
            if (isAtLeast(
                    status,
                    CareStatus.REF_PATIENT_ARRIVED)) {

                events.add(
                        event(
                                "Patient Arrived",
                                referral.getStatusUpdatedAt(),
                                "DONE",
                                facility,
                                "Patient arrived at the referred facility."
                        )
                );
            }


            // CONSULTATION COMPLETED
            if (isAtLeast(
                    status,
                    CareStatus.REF_CONSULTATION_COMPLETED)) {

                events.add(
                        event(
                                "Consultation Completed",
                                referral.getStatusUpdatedAt(),
                                "DONE",
                                facility,
                                "Consultation was completed."
                        )
                );
            }


            // FOLLOW-UP REQUIRED
            if (CareStatus.REF_FOLLOW_UP_REQUIRED
                    .equals(status)
                    || CareStatus.REF_COMPLETED
                    .equals(status)) {

                events.add(
                        event(
                                "Follow-up Required",
                                referral.getStatusUpdatedAt(),
                                "FOLLOW_UP_REQUIRED",
                                facility,
                                "Patient requires follow-up care."
                        )
                );
            }
        }


        // =====================================================
        // 5. APPOINTMENTS
        // =====================================================

        List<Appointment> appointments =
                appointmentRepository
                        .findByPatientOrderByAppdateDesc(
                                patient);

        for (Appointment appointment :
                appointments) {

            String status =
                    CareStatus.normalizeAppointment(
                            appointment.getStatus());

            String facility =
                    appointment.getHospital() != null
                            ? appointment.getHospital()
                                    .getHospitalName()
                            : null;


            events.add(
                    event(
                            "Appointment",
                            appointment.getCreatedAt(),
                            status,
                            facility,
                            appointment.getComplaints()
                    )
            );


            // APPOINTMENT COMPLETED
            if ("COMPLETED".equalsIgnoreCase(status)
                    || "DONE".equalsIgnoreCase(status)) {

                events.add(
                        event(
                                "Consultation Completed",
                                appointment.getCreatedAt(),
                                "DONE",
                                facility,
                                "Appointment/consultation completed."
                        )
                );
            }
        }


        // =====================================================
        // 6. FOLLOW UPS
        // =====================================================

        List<FollowUp> followUps =
                followUpRepository
                        .findByPatientOrderByDueDateDesc(
                                patient);

        for (FollowUp followUp :
                followUps) {

            String status =
                    followUp.getStatus();

            String label;

            if (CareStatus.FOLLOW_COMPLETED
                    .equals(status)) {

                label =
                        "Follow-up Completed";

            } else {

                label =
                        "Follow-up Scheduled";
            }

            events.add(
                    event(
                            label,
                            followUp.getCreatedAt(),
                            status,
                            null,
                            followUp.getNotes()
                    )
            );
        }


        // =====================================================
        // 7. SORT CHRONOLOGICALLY
        // =====================================================

        events.sort(
                Comparator.comparing(
                        CareJourneyEventDto::getOccurredAt,
                        Comparator.nullsLast(
                                Comparator.naturalOrder()
                        )
                )
        );

        return events;
    }


    // =========================================================
    // REFERRAL STATUS ORDER
    // =========================================================

    private boolean isAtLeast(
            String current,
            String checkpoint) {

        if (current == null
                || checkpoint == null) {

            return false;
        }

        List<String> order =
                List.of(
                        CareStatus.REF_CREATED,
                        CareStatus.REF_ACCEPTED,
                        CareStatus.REF_APPOINTMENT_BOOKED,
                        CareStatus.REF_PATIENT_ARRIVED,
                        CareStatus.REF_CONSULTATION_COMPLETED,
                        CareStatus.REF_FOLLOW_UP_REQUIRED,
                        CareStatus.REF_COMPLETED
                );

        int currentIndex =
                order.indexOf(current);

        int checkpointIndex =
                order.indexOf(checkpoint);

        if (currentIndex == -1
                || checkpointIndex == -1) {

            return false;
        }

        return currentIndex >= checkpointIndex;
    }


    // =========================================================
    // EVENT CREATOR
    // =========================================================

    private CareJourneyEventDto event(
            String name,
            LocalDateTime at,
            String status,
            String facility,
            String notes) {

        CareJourneyEventDto dto =
                new CareJourneyEventDto();

        dto.setEvent(name);
        dto.setOccurredAt(at);
        dto.setStatus(status);
        dto.setFacilityName(facility);
        dto.setNotes(notes);

        return dto;
    }
}