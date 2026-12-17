package com.innovation.lombokprg.controller;

import java.time.LocalDateTime;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import com.innovation.lombokprg.dto.FacilityRequestDecision;
import com.innovation.lombokprg.dto.FacilityRequestDto;
import com.innovation.lombokprg.dto.ReferralCreateRequest;
import com.innovation.lombokprg.model.Appointment;
import com.innovation.lombokprg.model.CareStatus;
import com.innovation.lombokprg.model.Hospital;
import com.innovation.lombokprg.model.Patient;
import com.innovation.lombokprg.model.Referral;
import com.innovation.lombokprg.model.User;
import com.innovation.lombokprg.repository.AppointmentRepository;
import com.innovation.lombokprg.repository.HospitalRepository;
import com.innovation.lombokprg.repository.PatientRepository;
import com.innovation.lombokprg.repository.ReferralRepository;
import com.innovation.lombokprg.repository.UserRepository;
import com.innovation.lombokprg.service.CareCoordinationService;
import com.innovation.lombokprg.service.CurrentUserService;
import com.innovation.lombokprg.service.NotificationService;

@RestController
@RequestMapping("/api/facility-workflow")
public class FacilityWorkflowController {

    private final CurrentUserService currentUserService;
    private final CareCoordinationService coordinationService;
    private final ReferralRepository referralRepository;
    private final AppointmentRepository appointmentRepository;
    private final PatientRepository patientRepository;
    private final HospitalRepository hospitalRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;

    public FacilityWorkflowController(
            CurrentUserService currentUserService,
            CareCoordinationService coordinationService,
            ReferralRepository referralRepository,
            AppointmentRepository appointmentRepository,
            PatientRepository patientRepository,
            HospitalRepository hospitalRepository,
            UserRepository userRepository,
            NotificationService notificationService) {

        this.currentUserService = currentUserService;
        this.coordinationService = coordinationService;
        this.referralRepository = referralRepository;
        this.appointmentRepository = appointmentRepository;
        this.patientRepository = patientRepository;
        this.hospitalRepository = hospitalRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
    }

    // =========================================================
    // ASHA: CREATE APPOINTMENT / REFERRAL REQUEST
    // =========================================================

    @PostMapping("/requests")
    @PreAuthorize("hasRole('ASHA')")
    @Transactional
    public Referral createRequest(
            @RequestBody ReferralCreateRequest request) {

        User asha = currentUserService.requireUser();

        Referral referral =
                coordinationService.createReferral(request, asha);

        Hospital destination = referral.getToHospital();
        Patient patient = referral.getPatient();

        if (destination == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A destination facility is required.");
        }

        List<User> assignedStaff =
                userRepository.findByAssignedHospital_Id(
                        destination.getId());

        for (User staff : assignedStaff) {
            if (isFacilityStaff(staff)) {
                notificationService.notifyUser(
                        staff,
                        "New appointment request",
                        "ASHA " + asha.getUsername()
                                + " submitted request #" + referral.getId()
                                + ". Review it in your facility dashboard.",
                        "FACILITY_REQUEST",
                        patient != null ? patient.getId() : null);
            }
        }

        return referral;
    }

    // =========================================================
    // STAFF: PENDING REQUESTS
    // =========================================================

    @GetMapping("/requests")
    @PreAuthorize("hasRole('FACILITY_STAFF')")
    @Transactional(readOnly = true)
    public List<FacilityRequestDto> getRequests() {

        Hospital hospital = requireAssignedStaff().getAssignedHospital();

        return referralRepository
                .findByToHospital_IdOrderByReferralTimeDesc(
                        hospital.getId())
                .stream()
                .filter(referral ->
                        CareStatus.REF_CREATED.equalsIgnoreCase(
                                referral.getReferralStatus()))
                .map(this::toRequestDto)
                .toList();
    }

    // =========================================================
    // STAFF: APPROVE OR DECLINE REQUEST
    // =========================================================

    @PutMapping("/requests/{referralId}/decision")
    @PreAuthorize("hasRole('FACILITY_STAFF')")
    @Transactional
    public Map<String, Object> decideRequest(
            @PathVariable Long referralId,
            @RequestBody FacilityRequestDecision request) {

        User staff = requireAssignedStaff();

        if (request == null || request.getDecision() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Decision is required.");
        }

        String decision =
                request.getDecision().trim().toUpperCase(Locale.ROOT);

        if (!decision.equals("APPROVE")
                && !decision.equals("DECLINE")) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Decision must be APPROVE or DECLINE.");
        }

        Referral referral = referralRepository.findById(referralId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Referral request not found."));

        assertDestinationIsAssignedFacility(
                referral, staff.getAssignedHospital());

        if (!CareStatus.REF_CREATED.equalsIgnoreCase(
                referral.getReferralStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This request has already been processed.");
        }

        Patient patient = referral.getPatient();

        if (patient == null) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "The referral has no linked patient.");
        }

        Hospital destination = referral.getToHospital();

        if (decision.equals("DECLINE")) {

            if (request.getResponseNotes() == null
                    || request.getResponseNotes().isBlank()) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Enter a reason for declining the request.");
            }

            referral.setReferralStatus("DECLINED");

            appendNotes(
                    referral,
                    "Facility response: "
                            + request.getResponseNotes().trim());

            referral.setStatusUpdatedAt(LocalDateTime.now());
            referralRepository.save(referral);

            notifyReferralParties(
                    referral,
                    "Appointment request declined",
                    "Facility " + destination.getHospitalName()
                            + " declined referral #" + referral.getId()
                            + ". Reason: "
                            + request.getResponseNotes().trim());

            return decisionResponse(referral, "DECLINED", null);
        }

        if (request.getAppdate() == null
                || request.getApptime() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Select a confirmed appointment date and time.");
        }

        LocalDateTime scheduled =
                LocalDateTime.of(
                        request.getAppdate(),
                        request.getApptime());

        if (scheduled.isBefore(LocalDateTime.now())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "The appointment must be in the future.");
        }

        if (referral.getAppointment() != null) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "An appointment already exists for this referral.");
        }

        Appointment appointment = new Appointment();

        appointment.setPatient(patient);
        appointment.setHospital(destination);
        appointment.setReferral(referral);
        appointment.setScreening(referral.getScreening());

        if (patient.getUser() != null) {
            appointment.setCitizen(patient.getUser());
            appointment.setUsername(
                    patient.getUser().getUsername());
        } else if (referral.getCreatedBy() != null) {
            appointment.setUsername(
                    referral.getCreatedBy().getUsername());
        } else {
            appointment.setUsername(staff.getUsername());
        }

        appointment.setAppdate(request.getAppdate());
        appointment.setApptime(request.getApptime());

        appointment.setComplaints(
                request.getComplaints() == null
                        || request.getComplaints().isBlank()
                        ? referral.getReason()
                        : request.getComplaints().trim());

        appointment.setStatus(CareStatus.APPT_CONFIRMED);
        appointment.setCreatedAt(LocalDateTime.now());

        Appointment savedAppointment =
                appointmentRepository.save(appointment);

        referral.setAppointment(savedAppointment);
        referral.setReferralStatus(
                CareStatus.REF_APPOINTMENT_BOOKED);

        if (request.getResponseNotes() != null
                && !request.getResponseNotes().isBlank()) {
            appendNotes(
                    referral,
                    "Appointment confirmation: "
                            + request.getResponseNotes().trim());
        }

        referral.setStatusUpdatedAt(LocalDateTime.now());
        referralRepository.save(referral);

        // Add the hospital address and Google Maps directions.
        String address = hospitalLocation(destination);
        String mapsUrl = googleMapsUrl(destination);

        StringBuilder message = new StringBuilder()
                .append("Your appointment at ")
                .append(destination.getHospitalName())
                .append(" is confirmed for ")
                .append(savedAppointment.getAppdate())
                .append(" at ")
                .append(savedAppointment.getApptime())
                .append(".\nHospital address: ")
                .append(address);

        if (mapsUrl != null && !mapsUrl.isBlank()) {
            message.append("\nGoogle Maps directions: ")
                    .append(mapsUrl);
        }

        // Notify the request-creating ASHA, assigned ASHA and patient.
        notifyReferralParties(
                referral,
                "Appointment confirmed",
                message.toString());

        return decisionResponse(
                referral, "APPROVED", savedAppointment);
    }

    // =========================================================
    // STAFF: APPOINTMENTS AT ASSIGNED FACILITY
    // =========================================================

    @GetMapping("/appointments")
    @PreAuthorize("hasRole('FACILITY_STAFF')")
    @Transactional(readOnly = true)
    public List<Map<String, Object>> getAppointments() {

        Hospital hospital = requireAssignedStaff().getAssignedHospital();

        return appointmentRepository
                .findByHospital_IdOrderByAppdateDesc(
                        hospital.getId())
                .stream()
                .map(this::appointmentToMap)
                .toList();
    }

    // =========================================================
    // STAFF: REFERRALS TO / FROM ASSIGNED FACILITY
    // =========================================================

    @GetMapping("/referrals")
    @PreAuthorize("hasRole('FACILITY_STAFF')")
    @Transactional(readOnly = true)
    public List<Map<String, Object>> getReferrals() {

        Hospital hospital = requireAssignedStaff().getAssignedHospital();

        Map<Long, Referral> unique = new LinkedHashMap<>();

        referralRepository
                .findByToHospital_IdOrderByReferralTimeDesc(
                        hospital.getId())
                .forEach(referral ->
                        unique.put(referral.getId(), referral));

        referralRepository
                .findByFromHospital_IdOrderByReferralTimeDesc(
                        hospital.getId())
                .forEach(referral ->
                        unique.put(referral.getId(), referral));

        return unique.values()
                .stream()
                .map(this::referralToMap)
                .toList();
    }

    // =========================================================
    // STAFF: PATIENTS PREVIOUSLY ASSOCIATED WITH FACILITY
    // =========================================================

    @GetMapping("/patients")
    @PreAuthorize("hasRole('FACILITY_STAFF')")
    @Transactional(readOnly = true)
    public List<Map<String, Object>> getPatients() {

        Hospital hospital = requireAssignedStaff().getAssignedHospital();

        return linkedPatients(hospital).stream()
                .map(this::patientToMap)
                .toList();
    }

    // =========================================================
    // STAFF: CREATE OUTGOING REFERRAL
    // =========================================================

    @PostMapping("/referrals")
    @PreAuthorize("hasRole('FACILITY_STAFF')")
    @Transactional
    public Map<String, Object> createOutgoingReferral(
            @RequestBody ReferralCreateRequest request) {

        User staff = requireAssignedStaff();
        Hospital source = staff.getAssignedHospital();

        if (request == null
                || request.getPatientId() == null
                || request.getToHospitalId() == null
                || request.getReason() == null
                || request.getReason().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Patient, destination facility and referral reason are required.");
        }

        Patient patient = patientRepository
                .findById(request.getPatientId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Patient not found."));

        if (!isPatientLinkedToFacility(patient, source)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "This patient is not associated with your facility.");
        }

        Hospital destination = hospitalRepository
                .findById(request.getToHospitalId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Destination facility not found."));

        if (source.getId().equals(destination.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Select a different destination facility.");
        }

        Referral referral = new Referral();

        referral.setPatient(patient);
        referral.setFromHospital(source);
        referral.setToHospital(destination);
        referral.setReason(request.getReason().trim());
        referral.setNotes(request.getNotes());
        referral.setCreatedBy(staff);
        referral.setReferralStatus(CareStatus.REF_CREATED);
        referral.setReferralTime(LocalDateTime.now());
        referral.setStatusUpdatedAt(LocalDateTime.now());

        Referral saved = referralRepository.save(referral);

        for (User destinationStaff :
                userRepository.findByAssignedHospital_Id(
                        destination.getId())) {
            if (isFacilityStaff(destinationStaff)) {
                notificationService.notifyUser(
                        destinationStaff,
                        "Incoming referral",
                        "Facility " + source.getHospitalName()
                                + " created referral #" + saved.getId()
                                + " for a patient.",
                        "REFERRAL",
                        patient.getId());
            }
        }

        notifyReferralParties(
                saved,
                "Referral created",
                "A referral was created to "
                        + destination.getHospitalName() + ".");

        return referralToMap(saved);
    }

    // =========================================================
    // SHARED HELPERS
    // =========================================================

    private User requireAssignedStaff() {

        User staff = currentUserService.requireUser();

        if (!isFacilityStaff(staff)
                || staff.getAssignedHospital() == null
                || staff.getAssignedHospital().getId() == null) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This staff account has no assigned hospital.");
        }

        return staff;
    }

    private boolean isFacilityStaff(User user) {
        return user != null
                && "FACILITY_STAFF".equalsIgnoreCase(user.getRole());
    }

    private void assertDestinationIsAssignedFacility(
            Referral referral,
            Hospital assignedHospital) {

        if (referral.getToHospital() == null
                || assignedHospital == null
                || !assignedHospital.getId().equals(
                        referral.getToHospital().getId())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "This request is not addressed to your facility.");
        }
    }

    private FacilityRequestDto toRequestDto(Referral referral) {

        Patient patient = referral.getPatient();
        Hospital hospital = referral.getToHospital();

        return FacilityRequestDto.builder()
                .referralId(referral.getId())
                .patientId(patient != null ? patient.getId() : null)
                .patientName(
                        patient != null ? patient.getPatientName() : null)
                .patientAge(patient != null ? patient.getAge() : null)
                .patientGender(
                        patient != null ? patient.getGender() : null)
                .patientPhone(patient != null ? patient.getPhone() : null)
                .patientVillage(
                        patient != null ? patient.getVillage() : null)
                .facilityId(hospital != null ? hospital.getId() : null)
                .facilityName(
                        hospital != null ? hospital.getHospitalName() : null)
                .reason(referral.getReason())
                .notes(referral.getNotes())
                .status(referral.getReferralStatus())
                .requestedAt(referral.getReferralTime())
                .build();
    }

    private List<Patient> linkedPatients(Hospital hospital) {

        Map<Long, Patient> patients = new LinkedHashMap<>();

        patientRepository
                .findByHospital_IdOrderByAdmissionDateDesc(
                        hospital.getId())
                .forEach(patient ->
                        patients.put(patient.getId(), patient));

        appointmentRepository
                .findByHospital_IdOrderByAppdateDesc(
                        hospital.getId())
                .stream()
                .map(Appointment::getPatient)
                .filter(patient -> patient != null)
                .forEach(patient ->
                        patients.put(patient.getId(), patient));

        referralRepository
                .findByToHospital_IdOrderByReferralTimeDesc(
                        hospital.getId())
                .stream()
                .map(Referral::getPatient)
                .filter(patient -> patient != null)
                .forEach(patient ->
                        patients.put(patient.getId(), patient));

        referralRepository
                .findByFromHospital_IdOrderByReferralTimeDesc(
                        hospital.getId())
                .stream()
                .map(Referral::getPatient)
                .filter(patient -> patient != null)
                .forEach(patient ->
                        patients.put(patient.getId(), patient));

        return new ArrayList<>(patients.values());
    }

    private boolean isPatientLinkedToFacility(
            Patient patient,
            Hospital hospital) {

        if (patient.getHospital() != null
                && patient.getHospital().getId().equals(
                        hospital.getId())) {
            return true;
        }

        boolean hasAppointment = appointmentRepository
                .findByHospital_IdOrderByAppdateDesc(hospital.getId())
                .stream()
                .anyMatch(appointment ->
                        appointment.getPatient() != null
                        && appointment.getPatient().getId()
                                .equals(patient.getId()));

        if (hasAppointment) {
            return true;
        }

        return referralRepository
                .findByPatientOrderByReferralTimeDesc(patient)
                .stream()
                .anyMatch(referral ->
                        (referral.getFromHospital() != null
                         && referral.getFromHospital().getId()
                                .equals(hospital.getId()))
                        || (referral.getToHospital() != null
                         && referral.getToHospital().getId()
                                .equals(hospital.getId())));
    }

    private Map<String, Object> patientToMap(Patient patient) {

        Map<String, Object> map = new LinkedHashMap<>();

        map.put("id", patient.getId());
        map.put("patientName", patient.getPatientName());
        map.put("age", patient.getAge());
        map.put("gender", patient.getGender());
        map.put("phone", patient.getPhone());
        map.put("village", patient.getVillage());

        return map;
    }

    private Map<String, Object> hospitalToMap(Hospital hospital) {

        if (hospital == null) {
            return null;
        }

        Map<String, Object> map = new LinkedHashMap<>();

        map.put("id", hospital.getId());
        map.put("hospitalName", hospital.getHospitalName());
        map.put("facilityLevel", hospital.getFacilityLevel());
        map.put("village", hospital.getVillage());
        map.put("taluka", hospital.getTaluka());
        map.put("district", hospital.getDistrict());
        map.put("latitude", hospital.getLatitude());
        map.put("longitude", hospital.getLongitude());
        map.put("contactNumber", hospital.getContactNumber());

        return map;
    }

    private Map<String, Object> appointmentToMap(
            Appointment appointment) {

        Map<String, Object> map = new LinkedHashMap<>();

        map.put("appid", appointment.getAppid());
        map.put("appdate", appointment.getAppdate());
        map.put("apptime", appointment.getApptime());
        map.put("status", appointment.getStatus());
        map.put("complaints", appointment.getComplaints());
        map.put("createdAt", appointment.getCreatedAt());

        map.put(
                "patient",
                appointment.getPatient() != null
                        ? patientToMap(appointment.getPatient())
                        : null);

        map.put(
                "hospital",
                hospitalToMap(appointment.getHospital()));

        return map;
    }

    private Map<String, Object> referralToMap(Referral referral) {

        Map<String, Object> map = new LinkedHashMap<>();

        map.put("id", referral.getId());
        map.put("reason", referral.getReason());
        map.put("notes", referral.getNotes());
        map.put("referralStatus", referral.getReferralStatus());
        map.put("referralTime", referral.getReferralTime());
        map.put("statusUpdatedAt", referral.getStatusUpdatedAt());

        map.put(
                "patient",
                referral.getPatient() != null
                        ? patientToMap(referral.getPatient())
                        : null);

        map.put(
                "fromHospital",
                hospitalToMap(referral.getFromHospital()));

        map.put(
                "toHospital",
                hospitalToMap(referral.getToHospital()));

        return map;
    }

    private void appendNotes(Referral referral, String note) {

        String existing = referral.getNotes();

        referral.setNotes(
                existing == null || existing.isBlank()
                        ? note
                        : existing + " | " + note);
    }

    private void notifyReferralParties(
            Referral referral,
            String title,
            String message) {

        Patient patient = referral.getPatient();
        Set<Long> notifiedUsers = new LinkedHashSet<>();

        User createdBy = referral.getCreatedBy();

        if (createdBy != null
                && "ASHA".equalsIgnoreCase(createdBy.getRole())) {
            notifyOnce(
                    createdBy,
                    title,
                    message,
                    patient != null ? patient.getId() : null,
                    notifiedUsers);
        }

        if (patient != null && patient.getAssignedAsha() != null) {
            notifyOnce(
                    patient.getAssignedAsha(),
                    title,
                    message,
                    patient.getId(),
                    notifiedUsers);
        }

        if (patient != null && patient.getUser() != null) {
            notifyOnce(
                    patient.getUser(),
                    title,
                    message,
                    patient.getId(),
                    notifiedUsers);
        }
    }

    private void notifyOnce(
            User recipient,
            String title,
            String message,
            Long patientId,
            Set<Long> notifiedUsers) {

        if (recipient == null || recipient.getId() == null) {
            return;
        }

        if (notifiedUsers.add(recipient.getId())) {
            notificationService.notifyUser(
                    recipient,
                    title,
                    message,
                    "FACILITY_WORKFLOW",
                    patientId);
        }
    }

    // =========================================================
    // GOOGLE MAPS DESTINATION
    // =========================================================

    private String hospitalLocation(Hospital hospital) {

        if (hospital == null) {
            return "Location unavailable";
        }

        List<String> parts = new ArrayList<>();

        if (hospital.getHospitalName() != null
                && !hospital.getHospitalName().isBlank()) {
            parts.add(hospital.getHospitalName().trim());
        }

        if (hospital.getVillage() != null
                && !hospital.getVillage().isBlank()) {
            parts.add(hospital.getVillage().trim());
        }

        if (hospital.getTaluka() != null
                && !hospital.getTaluka().isBlank()) {
            parts.add(hospital.getTaluka().trim());
        }

        if (hospital.getDistrict() != null
                && !hospital.getDistrict().isBlank()) {
            parts.add(hospital.getDistrict().trim());
        }

        return parts.isEmpty()
                ? "Location unavailable"
                : String.join(", ", parts);
    }

    private String googleMapsUrl(Hospital hospital) {

        if (hospital == null) {
            return null;
        }

        Double latitude = hospital.getLatitude();
        Double longitude = hospital.getLongitude();

        if (latitude != null
                && longitude != null
                && Double.isFinite(latitude)
                && Double.isFinite(longitude)
                && latitude >= -90.0
                && latitude <= 90.0
                && longitude >= -180.0
                && longitude <= 180.0) {

            String coordinates = latitude + "," + longitude;

            return "https://www.google.com/maps/dir/?api=1"
                    + "&destination="
                    + URLEncoder.encode(
                            coordinates,
                            StandardCharsets.UTF_8)
                    + "&travelmode=driving";
        }

        String address = hospitalLocation(hospital);

        if (address == null
                || address.isBlank()
                || "Location unavailable".equals(address)) {
            return null;
        }

        return "https://www.google.com/maps/dir/?api=1"
                + "&destination="
                + URLEncoder.encode(
                        address,
                        StandardCharsets.UTF_8)
                + "&travelmode=driving";
    }

    private Map<String, Object> decisionResponse(
            Referral referral,
            String decision,
            Appointment appointment) {

        Map<String, Object> response = new LinkedHashMap<>();

        response.put("referralId", referral.getId());
        response.put("decision", decision);
        response.put("referralStatus", referral.getReferralStatus());

        response.put(
                "appointmentId",
                appointment != null ? appointment.getAppid() : null);

        response.put(
                "appointmentDate",
                appointment != null ? appointment.getAppdate() : null);

        response.put(
                "appointmentTime",
                appointment != null ? appointment.getApptime() : null);

        response.put(
                "facilityName",
                referral.getToHospital() != null
                        ? referral.getToHospital().getHospitalName()
                        : null);

        return response;
    }
}