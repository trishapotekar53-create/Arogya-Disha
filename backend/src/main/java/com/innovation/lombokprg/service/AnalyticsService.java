package com.innovation.lombokprg.service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.innovation.lombokprg.dto.CareGapDto;
import com.innovation.lombokprg.model.Appointment;
import com.innovation.lombokprg.model.CareStatus;
import com.innovation.lombokprg.model.FollowUp;
import com.innovation.lombokprg.model.HealthScreening;
import com.innovation.lombokprg.model.HospitalResource;
import com.innovation.lombokprg.model.Patient;
import com.innovation.lombokprg.model.Referral;
import com.innovation.lombokprg.model.User;
import com.innovation.lombokprg.repository.AppointmentRepository;
import com.innovation.lombokprg.repository.FollowUpRepository;
import com.innovation.lombokprg.repository.HealthScreeningRepository;
import com.innovation.lombokprg.repository.HospitalRepository;
import com.innovation.lombokprg.repository.HospitalResourceRepository;
import com.innovation.lombokprg.repository.PatientRepository;
import com.innovation.lombokprg.repository.ReferralRepository;
import com.innovation.lombokprg.repository.UserRepository;

@Service
public class AnalyticsService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private HospitalRepository hospitalRepository;

    @Autowired
    private HealthScreeningRepository screeningRepository;

    @Autowired
    private ReferralRepository referralRepository;

    @Autowired
    private AppointmentRepository appointmentRepository;

    @Autowired
    private FollowUpRepository followUpRepository;

    @Autowired
    private PatientRepository patientRepository;

    @Autowired
    private HospitalResourceRepository resourceRepository;

    @Autowired
    private CareGapService careGapService;


    /*
     * ---------------------------------------------------------
     * EXISTING ADMIN ANALYTICS
     * ---------------------------------------------------------
     */
    public Map<String, Object> summary(User actor) {

        List<CareGapDto> gaps = careGapService.detect(actor);

        Map<String, Object> map = new HashMap<>();

        map.put(
                "totalCitizens",
                userRepository.countByRole("CITIZEN")
        );

        map.put(
                "totalAshaWorkers",
                userRepository.countByRole("ASHA")
        );

        map.put(
                "totalFacilities",
                hospitalRepository.count()
        );

        map.put(
                "totalPatients",
                patientRepository.count()
        );

        map.put(
                "totalScreenings",
                screeningRepository.count()
        );

        map.put(
                "highRiskCases",
                screeningRepository.countByRiskLevel(
                        CareStatus.RISK_HIGH
                )
        );

        map.put(
                "emergencyCases",
                screeningRepository.countByRiskLevel(
                        CareStatus.RISK_EMERGENCY
                )
        );

        map.put(
                "pendingReferrals",
                referralRepository.countByReferralStatus(
                        CareStatus.REF_CREATED
                )
                        + referralRepository.countByReferralStatus(
                                CareStatus.REF_ACCEPTED
                        )
        );

        map.put(
                "completedAppointments",
                appointmentRepository.countByStatus(
                        CareStatus.APPT_COMPLETED
                )
        );

        map.put(
                "pendingFollowUps",
                followUpRepository.countByStatus(
                        CareStatus.FOLLOW_PENDING
                )
        );

        map.put(
                "careGaps",
                gaps.size()
        );

        /*
         * System-level Operational Visibility
         */
        long totalFacilities = hospitalRepository.count();
        long activeRefs = referralRepository.countByReferralStatus(CareStatus.REF_CREATED)
                + referralRepository.countByReferralStatus(CareStatus.REF_ACCEPTED)
                + referralRepository.countByReferralStatus(CareStatus.REF_APPOINTMENT_BOOKED);

        map.put("facilitiesMonitored", totalFacilities);
        map.put("patientsInJourney", patientRepository.count());
        map.put("activeReferrals", activeRefs);
        map.put("facilitiesAtRisk", 1); // Satara District Hospital (Simulated Bottleneck Risk)
        map.put("facilitiesUnderWatch", 2); // GMC Satara & Phaltan CHC (Simulated Watch)
        map.put("facilitiesNormal", Math.max(0, totalFacilities - 3));
        map.put("criticalAlerts", screeningRepository.countByRiskLevel(CareStatus.RISK_EMERGENCY) + 1);


        /*
         * Risk distribution
         */
        map.put(
                "riskDistribution",
                Map.of(
                        "LOW",
                        screeningRepository.countByRiskLevel(
                                CareStatus.RISK_LOW
                        ),

                        "MEDIUM",
                        screeningRepository.countByRiskLevel(
                                CareStatus.RISK_MEDIUM
                        ),

                        "HIGH",
                        screeningRepository.countByRiskLevel(
                                CareStatus.RISK_HIGH
                        ),

                        "EMERGENCY",
                        screeningRepository.countByRiskLevel(
                                CareStatus.RISK_EMERGENCY
                        )
                )
        );


        /*
         * Referral lifecycle
         */
        map.put(
                "referralLifecycle",
                Map.of(
                        "CREATED",
                        referralRepository.countByReferralStatus(
                                CareStatus.REF_CREATED
                        ),

                        "ACCEPTED",
                        referralRepository.countByReferralStatus(
                                CareStatus.REF_ACCEPTED
                        ),

                        "APPOINTMENT_BOOKED",
                        referralRepository.countByReferralStatus(
                                CareStatus.REF_APPOINTMENT_BOOKED
                        ),

                        "PATIENT_ARRIVED",
                        referralRepository.countByReferralStatus(
                                CareStatus.REF_PATIENT_ARRIVED
                        ),

                        "CONSULTATION_COMPLETED",
                        referralRepository.countByReferralStatus(
                                CareStatus.REF_CONSULTATION_COMPLETED
                        ),

                        "FOLLOW_UP_REQUIRED",
                        referralRepository.countByReferralStatus(
                                CareStatus.REF_FOLLOW_UP_REQUIRED
                        ),

                        "COMPLETED",
                        referralRepository.countByReferralStatus(
                                CareStatus.REF_COMPLETED
                        )
                )
        );


        /*
         * Appointment status
         */
        map.put(
                "appointmentStatus",
                Map.of(
                        "PENDING",
                        appointmentRepository.countByStatus(
                                CareStatus.APPT_PENDING
                        ),

                        "CONFIRMED",
                        appointmentRepository.countByStatus(
                                CareStatus.APPT_CONFIRMED
                        ),

                        "COMPLETED",
                        appointmentRepository.countByStatus(
                                CareStatus.APPT_COMPLETED
                        ),

                        "CANCELLED",
                        appointmentRepository.countByStatus(
                                CareStatus.APPT_CANCELLED
                        )
                )
        );


        /*
         * Facility resources
         */
        List<HospitalResource> resources =
                resourceRepository.findAll();

        List<Map<String, Object>> facilityResources =
                resources.stream()
                        .map(r -> {

                            Map<String, Object> resource =
                                    new HashMap<>();

                            resource.put(
                                    "hospital",
                                    r.getHospital() != null
                                            ? r.getHospital().getHospitalName()
                                            : "Unknown"
                            );

                            resource.put(
                                    "availableBeds",
                                    r.getAvailableBeds()
                            );

                            resource.put(
                                    "icu",
                                    r.getAvailableICUBeds()
                            );

                            resource.put(
                                    "oxygen",
                                    r.getOxygenCylinders()
                            );

                            resource.put(
                                    "ambulances",
                                    r.getAmbulances()
                            );

                            resource.put(
                                    "doctors",
                                    r.getAvailableDoctors()
                            );

                            return resource;
                        })
                        .toList();

        map.put(
                "facilityResources",
                facilityResources
        );


        /*
         * Care-gap categories
         */
        map.put(
                "careGapCategories",
                gaps.stream()
                        .collect(
                                Collectors.groupingBy(
                                        CareGapDto::getCategory,
                                        Collectors.counting()
                                )
                        )
        );

        map.put(
                "disclaimer",
                "Healthcare intelligence prototype. "
                        + "Not a clinical diagnosis system."
        );

        return map;
    }


    /*
     * ---------------------------------------------------------
     * PHC REVIEW DASHBOARD
     * ---------------------------------------------------------
     *
     * ADMIN represents the PHC/facility reviewer in the
     * current prototype.
     *
     * The dashboard connects:
     *
     * Patient
     *      ↓
     * Health Screening
     *      ↓
     * AI Risk
     *      ↓
     * PHC Review
     *
     */
    public Map<String, Object> phcDashboard(User actor) {

        Map<String, Object> dashboard =
                new HashMap<>();


        /*
         * Get all patients.
         */
        List<Patient> patients =
                patientRepository.findAll();


        /*
         * Patient review list.
         */
        List<Map<String, Object>> patientReviews =
                new ArrayList<>();


        long highRisk = 0;
        long emergency = 0;
        long screenedPatients = 0;


        for (Patient patient : patients) {

            /*
             * Get patient's screening history.
             */
            List<HealthScreening> screenings =
                    screeningRepository
                            .findByPatientOrderByScreeningDateDesc(
                                    patient
                            );


            HealthScreening latestScreening =
                    screenings.isEmpty()
                            ? null
                            : screenings.get(0);


            if (latestScreening != null) {

                screenedPatients++;


                if ("HIGH".equalsIgnoreCase(
                        latestScreening.getRiskLevel())) {

                    highRisk++;
                }


                if ("EMERGENCY".equalsIgnoreCase(
                        latestScreening.getRiskLevel())) {

                    emergency++;
                }
            }


            /*
             * Build patient review object.
             */
            Map<String, Object> review =
                    new HashMap<>();


            review.put(
                    "patientId",
                    patient.getId()
            );

            review.put(
                    "patientName",
                    patient.getPatientName()
            );

            review.put(
                    "age",
                    patient.getAge()
            );

            review.put(
                    "gender",
                    patient.getGender()
            );

            review.put(
                    "village",
                    patient.getVillage()
            );

            review.put(
                    "taluka",
                    patient.getTaluka()
            );

            review.put(
                    "district",
                    patient.getDistrict()
            );

            review.put(
                    "phone",
                    patient.getPhone()
            );

            review.put(
                    "patientStatus",
                    patient.getStatus()
            );


            /*
             * ASHA information.
             */
            if (patient.getAssignedAsha() != null) {

                review.put(
                        "ashaName",
                        patient.getAssignedAsha().getFullName()
                );

            } else if (patient.getCreatedBy() != null) {

                review.put(
                        "ashaName",
                        patient.getCreatedBy().getFullName()
                );

            } else {

                review.put(
                        "ashaName",
                        null
                );
            }


            /*
             * Latest screening information.
             */
            if (latestScreening != null) {

                review.put(
                        "screeningId",
                        latestScreening.getId()
                );

                review.put(
                        "screeningDate",
                        latestScreening.getScreeningDate()
                );

                review.put(
                        "riskLevel",
                        latestScreening.getRiskLevel()
                );

                review.put(
                        "riskScore",
                        latestScreening.getRiskScore()
                );

                review.put(
                        "symptoms",
                        latestScreening.getSymptoms()
                );

                review.put(
                        "recommendation",
                        latestScreening.getRecommendation()
                );

                review.put(
                        "recommendedHospital",
                        latestScreening.getRecommendedHospital()
                );

            } else {

                review.put(
                        "screeningId",
                        null
                );

                review.put(
                        "screeningDate",
                        null
                );

                review.put(
                        "riskLevel",
                        "NOT_SCREENED"
                );

                review.put(
                        "riskScore",
                        null
                );

                review.put(
                        "symptoms",
                        null
                );

                review.put(
                        "recommendation",
                        "Patient has not completed a health screening."
                );

                review.put(
                        "recommendedHospital",
                        null
                );
            }


            /*
             * Existing referral information.
             */
            List<Referral> referrals =
                    referralRepository
                            .findByPatientOrderByReferralTimeDesc(
                                    patient
                            );


            Referral activeReferral =
                    referrals.stream()
                            .filter(r ->
                                    r.getReferralStatus() != null
                                    && !CareStatus.REF_COMPLETED
                                            .equals(r.getReferralStatus())
                            )
                            .findFirst()
                            .orElse(null);


            if (activeReferral != null) {

                review.put(
                        "referralId",
                        activeReferral.getId()
                );

                review.put(
                        "referralStatus",
                        activeReferral.getReferralStatus()
                );

                review.put(
                        "referralReason",
                        activeReferral.getReason()
                );

            } else {

                review.put(
                        "referralId",
                        null
                );

                review.put(
                        "referralStatus",
                        null
                );

                review.put(
                        "referralReason",
                        null
                );
            }


            /*
             * Add only useful records to the review list.
             *
             * Patients with a screening are prioritised,
             * followed by patients who are not screened.
             */
            patientReviews.add(review);
        }


        /*
         * Sort:
         *
         * EMERGENCY
         * HIGH
         * MEDIUM
         * LOW
         * NOT_SCREENED
         */
        patientReviews.sort((a, b) -> {

            int priorityA =
                    riskPriority(
                            (String) a.get("riskLevel")
                    );

            int priorityB =
                    riskPriority(
                            (String) b.get("riskLevel")
                    );

            return Integer.compare(
                    priorityA,
                    priorityB
            );
        });


        /*
         * Referral counts for PHC.
         */
        long pendingReferrals =
                referralRepository.countByReferralStatus(
                        CareStatus.REF_CREATED
                )
                +
                referralRepository.countByReferralStatus(
                        CareStatus.REF_ACCEPTED
                );


        /*
         * Care gaps.
         */
        List<CareGapDto> gaps =
                careGapService.detect(actor);


        /*
         * Dashboard statistics.
         */
        dashboard.put(
                "totalPatients",
                patients.size()
        );

        dashboard.put(
                "screenedPatients",
                screenedPatients
        );

        dashboard.put(
                "unscreenedPatients",
                patients.size() - screenedPatients
        );

        dashboard.put(
                "highRiskCases",
                highRisk
        );

        dashboard.put(
                "emergencyCases",
                emergency
        );

        dashboard.put(
                "pendingReferrals",
                pendingReferrals
        );

        dashboard.put(
                "careGaps",
                gaps.size()
        );

        dashboard.put(
                "patients",
                patientReviews
        );

        dashboard.put(
                "urgentPatients",
                patientReviews.stream()
                        .filter(p -> {
                            String risk =
                                    (String) p.get("riskLevel");

                            return "HIGH".equalsIgnoreCase(risk)
                                    || "EMERGENCY".equalsIgnoreCase(risk);
                        })
                        .toList()
        );

        dashboard.put(
                "disclaimer",
                "AI-assisted preliminary risk assessment. "
                        + "Clinical decisions must be made by qualified healthcare professionals."
        );


        return dashboard;
    }


    /*
     * Risk sorting priority.
     */
    private int riskPriority(String risk) {

        if ("EMERGENCY".equalsIgnoreCase(risk)) {
            return 1;
        }

        if ("HIGH".equalsIgnoreCase(risk)) {
            return 2;
        }

        if ("MEDIUM".equalsIgnoreCase(risk)) {
            return 3;
        }

        if ("LOW".equalsIgnoreCase(risk)) {
            return 4;
        }

        return 5;
    }
}