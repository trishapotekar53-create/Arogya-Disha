package com.innovation.lombokprg.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.innovation.lombokprg.dto.AppointmentBookRequest;
import com.innovation.lombokprg.dto.FollowUpRequest;
import com.innovation.lombokprg.dto.ReferralCreateRequest;
import com.innovation.lombokprg.exception.ForbiddenException;
import com.innovation.lombokprg.exception.ResourceNotFoundException;
import com.innovation.lombokprg.model.Appointment;
import com.innovation.lombokprg.model.CareStatus;
import com.innovation.lombokprg.model.FollowUp;
import com.innovation.lombokprg.model.HealthScreening;
import com.innovation.lombokprg.model.Hospital;
import com.innovation.lombokprg.model.Patient;
import com.innovation.lombokprg.model.Referral;
import com.innovation.lombokprg.model.User;
import com.innovation.lombokprg.repository.AppointmentRepository;
import com.innovation.lombokprg.repository.FollowUpRepository;
import com.innovation.lombokprg.repository.HealthScreeningRepository;
import com.innovation.lombokprg.repository.HospitalRepository;
import com.innovation.lombokprg.repository.PatientRepository;
import com.innovation.lombokprg.repository.ReferralRepository;

@Service
@Transactional
public class CareCoordinationService {

    @Autowired
    private PatientRepository patientRepository;

    @Autowired
    private HospitalRepository hospitalRepository;

    @Autowired
    private ReferralRepository referralRepository;

    @Autowired
    private AppointmentRepository appointmentRepository;

    @Autowired
    private FollowUpRepository followUpRepository;

    @Autowired
    private HealthScreeningRepository screeningRepository;

    @Autowired
    private PatientAccessService patientAccessService;

    @Autowired
    private NotificationService notificationService;


    // =========================================================
    // CREATE REFERRAL
    // =========================================================

    public Referral createReferral(
            ReferralCreateRequest request,
            User actor) {

        validateActor(actor);

        if (!isAsha(actor) && !isAdmin(actor)) {
            throw new ForbiddenException(
                    "Only ASHA or ADMIN can create referrals");
        }

        if (request == null) {
            throw new IllegalArgumentException(
                    "Referral request is required");
        }

        if (request.getPatientId() == null) {
            throw new IllegalArgumentException(
                    "Patient is required");
        }

        if (request.getToHospitalId() == null) {
            throw new IllegalArgumentException(
                    "Destination facility is required");
        }

        if (request.getReason() == null
                || request.getReason().isBlank()) {
            throw new IllegalArgumentException(
                    "Referral reason is required");
        }

        Patient patient =
                requirePatient(
                        request.getPatientId(),
                        actor);

        Hospital destination =
                hospitalRepository
                        .findById(request.getToHospitalId())
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Destination facility not found"));

        Referral referral = new Referral();

        referral.setPatient(patient);

        if (request.getFromHospitalId() != null) {

            Hospital source =
                    hospitalRepository
                            .findById(
                                    request.getFromHospitalId())
                            .orElse(null);

            referral.setFromHospital(source);
        }

        referral.setToHospital(destination);

        referral.setReason(
                request.getReason().trim());

        referral.setNotes(
                request.getNotes());

        /*
         * Every new referral starts here.
         */
        referral.setReferralStatus(
                CareStatus.REF_CREATED);

        referral.setReferralTime(
                LocalDateTime.now());

        referral.setStatusUpdatedAt(
                LocalDateTime.now());

        referral.setCreatedBy(actor);

        /*
         * Attach screening when available.
         */
        if (request.getScreeningId() != null) {

            screeningRepository
                    .findById(request.getScreeningId())
                    .ifPresent(referral::setScreening);
        }

        Referral saved =
                referralRepository.save(referral);

        /*
         * Notify patient.
         */
        if (patient.getUser() != null) {

            notificationService.notifyUser(
                    patient.getUser(),
                    "Referral created",
                    "Referral to "
                            + destination.getHospitalName()
                            + " has been created.",
                    "REFERRAL",
                    patient.getId());
        }

        return saved;
    }


    // =========================================================
    // UPDATE REFERRAL STATUS
    // =========================================================

    public Referral updateReferralStatus(
            Long id,
            String status,
            User actor) {

        validateActor(actor);

        Referral referral =
                referralRepository
                        .findById(id)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Referral not found"));

        if (!isAsha(actor) && !isAdmin(actor)) {

            throw new ForbiddenException(
                    "Not allowed to update referral");
        }

        /*
         * ASHA may monitor the referral but cannot act
         * as the receiving facility.
         */
        if (isAsha(actor)
                && (CareStatus.REF_ACCEPTED.equals(
                        CareStatus.normalizeReferral(status))
                    || CareStatus.REF_APPOINTMENT_BOOKED.equals(
                        CareStatus.normalizeReferral(status)))) {

            throw new ForbiddenException(
                    "ASHA cannot accept or book the receiving facility referral");
        }

        /*
         * ASHA can modify only referrals created by them.
         */
        if (isAsha(actor)
                && referral.getCreatedBy() != null
                && referral.getCreatedBy().getId() != null
                && actor.getId() != null
                && !actor.getId().equals(
                        referral.getCreatedBy().getId())) {

            throw new ForbiddenException(
                    "You cannot modify this referral");
        }

        String normalized =
                CareStatus.normalizeReferral(status);

        String current =
                referral.getReferralStatus();

        if (!isValidReferralTransition(
                current,
                normalized)) {

            throw new IllegalArgumentException(
                    "Invalid referral status transition: "
                            + current
                            + " -> "
                            + normalized);
        }

        referral.setReferralStatus(normalized);

        referral.setStatusUpdatedAt(
                LocalDateTime.now());

        Referral saved =
                referralRepository.save(referral);

        /*
         * Notify patient when receiving facility accepts.
         */
        if (CareStatus.REF_ACCEPTED.equals(normalized)
                && referral.getPatient() != null
                && referral.getPatient().getUser() != null) {

            notificationService.notifyUser(
                    referral.getPatient().getUser(),
                    "Referral accepted",
                    "Your referral was accepted by the receiving facility.",
                    "REFERRAL",
                    referral.getPatient().getId());
        }

        return saved;
    }


    // =========================================================
    // BOOK APPOINTMENT
    // =========================================================

    public Appointment book(
            AppointmentBookRequest request,
            User actor) {

        validateActor(actor);

        /*
         * Only ASHA/Admin coordinate appointments.
         * A patient does not directly allot a government facility.
         */
        if (!isAsha(actor) && !isAdmin(actor)) {

            throw new ForbiddenException(
                    "Only ASHA or ADMIN can coordinate appointments");
        }

        if (request == null) {
            throw new IllegalArgumentException(
                    "Appointment request is required");
        }

        Patient patient;

        if (request.getPatientId() != null) {

            patient =
                    requirePatient(
                            request.getPatientId(),
                            actor);

        } else {

            throw new IllegalArgumentException(
                    "Patient is required");
        }

        if (request.getReferralId() == null) {

            throw new IllegalArgumentException(
                    "Referral is required for coordinated appointment booking");
        }

        Referral referral =
                referralRepository
                        .findById(request.getReferralId())
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Referral not found"));

        /*
         * Referral must belong to the selected patient.
         */
        if (referral.getPatient() == null
                || referral.getPatient().getId() == null
                || !referral.getPatient()
                        .getId()
                        .equals(patient.getId())) {

            throw new ForbiddenException(
                    "Referral does not belong to this patient");
        }

        /*
         * Facility must accept the referral first.
         */
        if (!CareStatus.REF_ACCEPTED.equals(
                referral.getReferralStatus())) {

            throw new IllegalArgumentException(
                    "Referral must be ACCEPTED before appointment booking");
        }

        /*
         * Prevent duplicate booking.
         */
        if (referral.getAppointment() != null) {

            throw new IllegalArgumentException(
                    "An appointment already exists for this referral");
        }

        if (request.getAppdate() == null) {

            throw new IllegalArgumentException(
                    "Appointment date is required");
        }

        if (request.getApptime() == null) {

            throw new IllegalArgumentException(
                    "Appointment time is required");
        }

        if (request.getAppdate()
                .isBefore(LocalDate.now())) {

            throw new IllegalArgumentException(
                    "Appointment date cannot be in the past");
        }

        Hospital destination =
                referral.getToHospital();

        if (destination == null) {

            throw new IllegalArgumentException(
                    "Referral has no destination facility");
        }

        Appointment appointment =
                new Appointment();

        appointment.setPatient(patient);

        appointment.setHospital(destination);

        appointment.setReferral(referral);

        if (referral.getScreening() != null) {

            appointment.setScreening(
                    referral.getScreening());
        }

        /*
         * Existing Appointment model requires username.
         */
        if (patient.getUser() != null) {

            appointment.setCitizen(
                    patient.getUser());

            appointment.setUsername(
                    patient.getUser().getUsername());

        } else {

            appointment.setCitizen(actor);

            appointment.setUsername(
                    actor.getUsername());
        }

        appointment.setAppdate(
                request.getAppdate());

        appointment.setApptime(
                request.getApptime());

        appointment.setComplaints(
                request.getComplaints() == null
                        || request.getComplaints().isBlank()
                        ? referral.getReason()
                        : request.getComplaints());

        /*
         * Appointment is confirmed by the coordinating
         * facility-side prototype.
         */
        appointment.setStatus(
                CareStatus.APPT_CONFIRMED);

        appointment.setCreatedAt(
                LocalDateTime.now());

        Appointment saved =
                appointmentRepository.save(appointment);

        /*
         * Link appointment back to referral.
         */
        referral.setAppointment(saved);

        referral.setReferralStatus(
                CareStatus.REF_APPOINTMENT_BOOKED);

        referral.setStatusUpdatedAt(
                LocalDateTime.now());

        referralRepository.save(referral);

        /*
         * Notify patient.
         */
        if (patient.getUser() != null) {

            notificationService.notifyUser(
                    patient.getUser(),
                    "Appointment confirmed",
                    "Your appointment is confirmed for "
                            + saved.getAppdate()
                            + ".",
                    "APPOINTMENT",
                    patient.getId());
        }

        return saved;
    }


    // =========================================================
    // GET REFERRALS
    // =========================================================

    @Transactional(readOnly = true)
    public List<Referral> referralsFor(
            User actor,
            Long patientId) {

        validateActor(actor);

        if (patientId != null) {

            Patient patient =
                    requirePatient(
                            patientId,
                            actor);

            return referralRepository
                    .findByPatientOrderByReferralTimeDesc(
                            patient);
        }

        /*
         * ADMIN sees all referrals.
         */
        if (isAdmin(actor)) {

            return referralRepository.findAll();
        }

        /*
         * ASHA sees referrals created by them.
         */
        if (isAsha(actor)) {

            return referralRepository
                    .findByCreatedByIdOrderByReferralTimeDesc(
                            actor.getId());
        }

        /*
         * CITIZEN sees only their own referrals.
         */
        return patientRepository
                .findByUser(actor)
                .map(referralRepository::
                        findByPatientOrderByReferralTimeDesc)
                .orElse(List.of());
    }


    // =========================================================
    // GET APPOINTMENTS
    // =========================================================

    @Transactional(readOnly = true)
    public List<Appointment> appointmentsFor(
            User actor,
            Long patientId) {

        validateActor(actor);

        if (patientId != null) {

            Patient patient =
                    requirePatient(
                            patientId,
                            actor);

            return appointmentRepository
                    .findByPatientOrderByAppdateDesc(
                            patient);
        }

        /*
         * ADMIN sees all appointments.
         */
        if (isAdmin(actor)) {

            return appointmentRepository.findAll();
        }

        /*
         * ASHA sees appointments of visible patients.
         */
        if (isAsha(actor)) {

            return patientAccessService
                    .visiblePatients(actor)
                    .stream()
                    .flatMap(patient ->
                            appointmentRepository
                                    .findByPatientOrderByAppdateDesc(
                                            patient)
                                    .stream())
                    .toList();
        }

        /*
         * Citizen sees their own appointments.
         */
        return appointmentRepository
                .findAllByUsername(
                        actor.getUsername());
    }


    // =========================================================
    // UPDATE APPOINTMENT STATUS
    // =========================================================

    public Appointment updateAppointmentStatus(
            Long appointmentId,
            String status,
            User actor) {

        validateActor(actor);

        if (!isAsha(actor) && !isAdmin(actor)) {

            throw new ForbiddenException(
                    "Only ASHA or ADMIN can update appointment status");
        }

        Appointment appointment =
                appointmentRepository
                        .findById(appointmentId)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Appointment not found"));

        String normalized =
                CareStatus.normalizeAppointment(status);

        appointment.setStatus(normalized);

        Appointment saved =
                appointmentRepository.save(appointment);

        /*
         * Keep referral lifecycle synchronized.
         */
        Referral referral =
                appointment.getReferral();

        if (referral != null) {

            String current =
                    referral.getReferralStatus();

            if (CareStatus.APPT_COMPLETED.equals(normalized)
                    && CareStatus.REF_PATIENT_ARRIVED.equals(current)) {

                referral.setReferralStatus(
                        CareStatus.REF_CONSULTATION_COMPLETED);

                referral.setStatusUpdatedAt(
                        LocalDateTime.now());

                referralRepository.save(referral);
            }

            /*
             * If appointment is cancelled, keep referral
             * at APPOINTMENT_BOOKED rather than falsely
             * marking consultation completed.
             */
        }

        return saved;
    }


    // =========================================================
    // CREATE FOLLOW-UP
    // =========================================================

    public FollowUp createFollowUp(
            FollowUpRequest request,
            User actor) {

        validateActor(actor);

        if (!isAsha(actor) && !isAdmin(actor)) {

            throw new ForbiddenException(
                    "Only ASHA or ADMIN can create follow-ups");
        }

        if (request == null) {

            throw new IllegalArgumentException(
                    "Follow-up request is required");
        }

        if (request.getPatientId() == null) {

            throw new IllegalArgumentException(
                    "Patient is required");
        }

        Patient patient =
                requirePatient(
                        request.getPatientId(),
                        actor);

        FollowUp followUp =
                new FollowUp();

        followUp.setPatient(patient);

        followUp.setDueDate(
                request.getDueDate());

        followUp.setFollowUpType(
                request.getFollowUpType());

        followUp.setNotes(
                request.getNotes());

        followUp.setStatus(
                CareStatus.FOLLOW_PENDING);

        followUp.setCreatedBy(actor);

        followUp.setCreatedAt(
                LocalDateTime.now());

        Referral referral = null;

        if (request.getReferralId() != null) {

            referral =
                    referralRepository
                            .findById(
                                    request.getReferralId())
                            .orElseThrow(() ->
                                    new ResourceNotFoundException(
                                            "Referral not found"));

            if (referral.getPatient() == null
                    || referral.getPatient().getId() == null
                    || !referral.getPatient()
                            .getId()
                            .equals(patient.getId())) {

                throw new ForbiddenException(
                        "Referral does not belong to this patient");
            }

            followUp.setReferral(referral);
        }

        if (request.getAppointmentId() != null) {

            Appointment appointment =
                    appointmentRepository
                            .findById(
                                    request.getAppointmentId())
                            .orElseThrow(() ->
                                    new ResourceNotFoundException(
                                            "Appointment not found"));

            if (appointment.getPatient() == null
                    || appointment.getPatient().getId() == null
                    || !appointment.getPatient()
                            .getId()
                            .equals(patient.getId())) {

                throw new ForbiddenException(
                        "Appointment does not belong to this patient");
            }

            followUp.setAppointment(
                    appointment);
        }

        FollowUp saved =
                followUpRepository.save(followUp);

        /*
         * Once follow-up is created for a completed
         * consultation, referral moves to
         * FOLLOW_UP_REQUIRED.
         */
        if (referral != null
                && CareStatus.REF_CONSULTATION_COMPLETED
                    .equals(referral.getReferralStatus())) {

            referral.setReferralStatus(
                    CareStatus.REF_FOLLOW_UP_REQUIRED);

            referral.setStatusUpdatedAt(
                    LocalDateTime.now());

            referralRepository.save(referral);
        }

        /*
         * Notify patient.
         */
        if (patient.getUser() != null) {

            notificationService.notifyUser(
                    patient.getUser(),
                    "Follow-up scheduled",
                    "A follow-up is scheduled for "
                            + saved.getDueDate()
                            + ".",
                    "FOLLOW_UP",
                    patient.getId());
        }

        /*
         * Notify assigned ASHA.
         */
        if (patient.getAssignedAsha() != null) {

            notificationService.notifyUser(
                    patient.getAssignedAsha(),
                    "Follow-up scheduled",
                    patient.getPatientName()
                            + " has a follow-up due on "
                            + saved.getDueDate()
                            + ".",
                    "FOLLOW_UP",
                    patient.getId());
        }

        return saved;
    }


    // =========================================================
    // UPDATE FOLLOW-UP STATUS
    // =========================================================

    public FollowUp updateFollowUpStatus(
            Long id,
            String status,
            User actor) {

        validateActor(actor);

        FollowUp followUp =
                followUpRepository
                        .findById(id)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Follow-up not found"));

        patientAccessService.assertAccess(
                actor,
                followUp.getPatient());

        if (status == null
                || status.isBlank()) {

            throw new IllegalArgumentException(
                    "Follow-up status is required");
        }

        String normalized =
                status.trim().toUpperCase();

        if (!CareStatus.FOLLOW_PENDING.equals(normalized)
                && !CareStatus.FOLLOW_COMPLETED.equals(normalized)
                && !CareStatus.FOLLOW_MISSED.equals(normalized)) {

            throw new IllegalArgumentException(
                    "Invalid follow-up status");
        }

        followUp.setStatus(normalized);

        if (CareStatus.FOLLOW_COMPLETED
                .equals(normalized)) {

            followUp.setCompletedDate(
                    LocalDate.now());

            Referral referral =
                    followUp.getReferral();

            if (referral != null
                    && CareStatus.REF_FOLLOW_UP_REQUIRED
                        .equals(referral.getReferralStatus())) {

                referral.setReferralStatus(
                        CareStatus.REF_COMPLETED);

                referral.setStatusUpdatedAt(
                        LocalDateTime.now());

                referralRepository.save(referral);
            }
        }

        return followUpRepository.save(followUp);
    }


    // =========================================================
    // GET FOLLOW-UPS
    // =========================================================

    @Transactional(readOnly = true)
    public List<FollowUp> followUpsFor(
            User actor,
            Long patientId) {

        validateActor(actor);

        if (patientId != null) {

            Patient patient =
                    requirePatient(
                            patientId,
                            actor);

            return followUpRepository
                    .findByPatientOrderByDueDateDesc(
                            patient);
        }

        /*
         * ADMIN sees all.
         */
        if (isAdmin(actor)) {

            return followUpRepository.findAll();
        }

        /*
         * ASHA sees follow-ups they created.
         */
        if (isAsha(actor)) {

            return followUpRepository
                    .findByCreatedByIdOrderByDueDateDesc(
                            actor.getId());
        }

        /*
         * Citizen sees their own follow-ups.
         */
        return patientRepository
                .findByUser(actor)
                .map(followUpRepository::
                        findByPatientOrderByDueDateDesc)
                .orElse(List.of());
    }


    // =========================================================
    // LATEST SCREENING
    // =========================================================

    @Transactional(readOnly = true)
    public HealthScreening latestScreening(
            Patient patient) {

        if (patient == null) {
            return null;
        }

        List<HealthScreening> screenings =
                screeningRepository
                        .findByPatientOrderByScreeningDateDesc(
                                patient);

        if (screenings.isEmpty()) {
            return null;
        }

        return screenings.get(0);
    }


    // =========================================================
    // REFERRAL LIFECYCLE VALIDATION
    // =========================================================

    private boolean isValidReferralTransition(
            String current,
            String next) {

        if (current == null) {
            return false;
        }

        if (current.equals(next)) {
            return true;
        }

        switch (current) {

            case CareStatus.REF_CREATED:
                return CareStatus.REF_ACCEPTED.equals(next);

            case CareStatus.REF_ACCEPTED:
                return CareStatus.REF_APPOINTMENT_BOOKED.equals(next);

            case CareStatus.REF_APPOINTMENT_BOOKED:
                return CareStatus.REF_PATIENT_ARRIVED.equals(next);

            case CareStatus.REF_PATIENT_ARRIVED:
                return CareStatus.REF_CONSULTATION_COMPLETED
                        .equals(next);

            case CareStatus.REF_CONSULTATION_COMPLETED:
                return CareStatus.REF_FOLLOW_UP_REQUIRED
                        .equals(next)
                        || CareStatus.REF_COMPLETED
                        .equals(next);

            case CareStatus.REF_FOLLOW_UP_REQUIRED:
                return CareStatus.REF_COMPLETED
                        .equals(next);

            case CareStatus.REF_COMPLETED:
                return false;

            default:
                return false;
        }
    }


    // =========================================================
    // ACCESS HELPERS
    // =========================================================

    private Patient requirePatient(
            Long id,
            User actor) {

        Patient patient =
                patientRepository
                        .findById(id)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Patient not found"));

        patientAccessService.assertAccess(
                actor,
                patient);

        return patient;
    }


    private void validateActor(User actor) {

        if (actor == null) {

            throw new ForbiddenException(
                    "Authenticated user is required");
        }
    }


    private boolean isAsha(User actor) {

        return actor != null
                && actor.getRole() != null
                && "ASHA".equalsIgnoreCase(
                        actor.getRole());
    }


    private boolean isAdmin(User actor) {

        return actor != null
                && actor.getRole() != null
                && "ADMIN".equalsIgnoreCase(
                        actor.getRole());
    }
}