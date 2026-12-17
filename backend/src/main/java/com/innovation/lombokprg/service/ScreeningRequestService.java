
package com.innovation.lombokprg.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.innovation.lombokprg.model.Patient;
import com.innovation.lombokprg.model.ScreeningRequest;
import com.innovation.lombokprg.model.User;
import com.innovation.lombokprg.repository.PatientRepository;
import com.innovation.lombokprg.repository.ScreeningRequestRepository;
import com.innovation.lombokprg.repository.UserRepository;

@Service
public class ScreeningRequestService {

    @Autowired
    private ScreeningRequestRepository screeningRequestRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PatientRepository patientRepository;

    @Autowired
    private NotificationService notificationService;

    // =========================================================
    // CURRENT LOGGED-IN USER
    // =========================================================

    private User getCurrentUser() {
        if (SecurityContextHolder.getContext().getAuthentication() == null) {
            throw new RuntimeException("Authentication is required");
        }

        String username = SecurityContextHolder.getContext()
                .getAuthentication()
                .getName();

        return userRepository.findByUsername(username)
                .orElseThrow(() ->
                        new RuntimeException("Current user not found"));
    }

    // =========================================================
    // SAFE PATIENT NAME
    // =========================================================

    private String getPatientDisplayName(User citizen) {
        if (citizen.getFullName() != null
                && !citizen.getFullName().isBlank()) {
            return citizen.getFullName().trim();
        }

        if (citizen.getUsername() != null
                && !citizen.getUsername().isBlank()) {
            return citizen.getUsername().trim();
        }

        return "Patient";
    }

    // =========================================================
    // GET OR CREATE PATIENT
    // =========================================================

    private Patient getOrCreatePatient(User citizen, User createdBy) {
        Patient patient = patientRepository.findByUser(citizen)
                .orElse(null);

        if (patient == null) {
            patient = new Patient();
            patient.setUser(citizen);
            patient.setCreatedBy(createdBy);
            patient.setAdmissionDate(LocalDateTime.now());
        }

        // The Patient entity requires a nonblank patientName.
        // Older user accounts may not have a fullName.
        if (patient.getPatientName() == null
                || patient.getPatientName().isBlank()) {
            patient.setPatientName(getPatientDisplayName(citizen));
        }

        // Complete missing patient profile information.
        if (patient.getGender() == null
                || patient.getGender().isBlank()) {
            patient.setGender(citizen.getGender());
        }

        if (patient.getAge() == null) {
            patient.setAge(citizen.getAge());
        }

        if (patient.getPhone() == null
                || patient.getPhone().isBlank()) {
            patient.setPhone(citizen.getPhone());
        }

        if (patient.getVillage() == null
                || patient.getVillage().isBlank()) {
            patient.setVillage(citizen.getVillage());
        }

        if (patient.getTaluka() == null
                || patient.getTaluka().isBlank()) {
            patient.setTaluka(citizen.getTaluka());
        }

        if (patient.getDistrict() == null
                || patient.getDistrict().isBlank()) {
            patient.setDistrict(citizen.getDistrict());
        }

        if (patient.getDisease() == null
                || patient.getDisease().isBlank()) {
            patient.setDisease("Not Specified");
        }

        if (patient.getSeverity() == null
                || patient.getSeverity().isBlank()) {
            patient.setSeverity("LOW");
        }

        if (patient.getStatus() == null
                || patient.getStatus().isBlank()) {
            patient.setStatus("ACTIVE");
        }

        if (patient.getCreatedBy() == null) {
            patient.setCreatedBy(createdBy);
        }

        if (patient.getAdmissionDate() == null) {
            patient.setAdmissionDate(LocalDateTime.now());
        }

        return patientRepository.save(patient);
    }

    // =========================================================
    // CITIZEN - CREATE SCREENING REQUEST
    // =========================================================

    @Transactional
    public ScreeningRequest createRequest() {
        User citizen = getCurrentUser();

        if (!"CITIZEN".equalsIgnoreCase(citizen.getRole())) {
            throw new RuntimeException(
                    "Only citizens can create screening requests");
        }

        Patient patient = getOrCreatePatient(citizen, citizen);

        List<ScreeningRequest> existing =
                screeningRequestRepository.findByCitizen(citizen);

        // Return an existing active request instead of creating duplicates.
        ScreeningRequest activeRequest = existing.stream()
                .filter(request -> {
                    String status = request.getStatus();

                    return "PENDING".equalsIgnoreCase(status)
                            || "ACCEPTED".equalsIgnoreCase(status)
                            || "IN_PROGRESS".equalsIgnoreCase(status);
                })
                .findFirst()
                .orElse(null);

        if (activeRequest != null) {
            if (activeRequest.getPatient() == null) {
                activeRequest.setPatient(patient);
                return screeningRequestRepository.save(activeRequest);
            }

            return activeRequest;
        }

        ScreeningRequest request = new ScreeningRequest();
        request.setCitizen(citizen);
        request.setPatient(patient);
        request.setStatus("PENDING");
        request.setRoomId(UUID.randomUUID().toString());
        request.setRequestedAt(LocalDateTime.now());

        ScreeningRequest saved = screeningRequestRepository.save(request);

        // Notify ASHA workers. Notification errors do not undo the request.
        try {
            List<User> ashaWorkers = userRepository.findByRole("ASHA");

            for (User asha : ashaWorkers) {
                try {
                    notificationService.notifyUser(
                            asha,
                            "New Screening Request",
                            getPatientDisplayName(citizen)
                                    + " has requested health screening.",
                            "SCREENING_REQUEST",
                            patient.getId());
                } catch (Exception exception) {
                    System.err.println(
                            "Unable to notify ASHA user "
                                    + asha.getUsername());
                    exception.printStackTrace();
                }
            }
        } catch (Exception exception) {
            System.err.println("Unable to load ASHA workers.");
            exception.printStackTrace();
        }

        return saved;
    }

    // =========================================================
    // CITIZEN - MY REQUESTS
    // =========================================================

    @Transactional(readOnly = true)
    public List<ScreeningRequest> myRequests() {
        User citizen = getCurrentUser();

        if (!"CITIZEN".equalsIgnoreCase(citizen.getRole())) {
            throw new RuntimeException(
                    "Only citizens can view their requests");
        }

        return screeningRequestRepository
                .findByCitizenOrderByRequestedAtDesc(citizen);
    }

    // =========================================================
    // ASHA - PENDING REQUESTS
    // =========================================================

    @Transactional(readOnly = true)
    public List<ScreeningRequest> pendingRequests() {
        User asha = getCurrentUser();

        if (!"ASHA".equalsIgnoreCase(asha.getRole())) {
            throw new RuntimeException(
                    "Only ASHA can view pending requests");
        }

        return screeningRequestRepository
                .findByStatusOrderByRequestedAtAsc("PENDING");
    }

    // =========================================================
    // ASHA - ACCEPT REQUEST
    // =========================================================

    @Transactional
    public ScreeningRequest acceptRequest(Long id) {
        User asha = getCurrentUser();

        if (!"ASHA".equalsIgnoreCase(asha.getRole())) {
            throw new RuntimeException(
                    "Only ASHA can accept requests");
        }

        ScreeningRequest request = screeningRequestRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Screening request not found"));

        if (!"PENDING".equalsIgnoreCase(request.getStatus())) {
            throw new RuntimeException(
                    "This screening request is not pending");
        }

        Patient patient = request.getPatient();

        if (patient == null) {
            patient = getOrCreatePatient(request.getCitizen(), asha);
            request.setPatient(patient);
        }

        patient.setAssignedAsha(asha);

        if (patient.getCreatedBy() == null) {
            patient.setCreatedBy(asha);
        }

        patientRepository.save(patient);

        request.setAsha(asha);
        request.setStatus("ACCEPTED");
        request.setAcceptedAt(LocalDateTime.now());

        ScreeningRequest saved = screeningRequestRepository.save(request);

        try {
            notificationService.notifyUser(
                    request.getCitizen(),
                    "Screening Request Accepted",
                    "Your screening request has been accepted by an ASHA worker.",
                    "SCREENING_ACCEPTED",
                    patient.getId());
        } catch (Exception exception) {
            exception.printStackTrace();
        }

        return saved;
    }

    // =========================================================
    // ASHA - START SCREENING
    // =========================================================

    @Transactional
    public ScreeningRequest startScreening(Long id) {
        User asha = getCurrentUser();

        if (!"ASHA".equalsIgnoreCase(asha.getRole())) {
            throw new RuntimeException(
                    "Only ASHA can start screening");
        }

        ScreeningRequest request = screeningRequestRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Screening request not found"));

        if (request.getAsha() == null
                || !Objects.equals(request.getAsha().getId(), asha.getId())) {
            throw new RuntimeException(
                    "This screening request is not assigned to you");
        }

        if ("IN_PROGRESS".equalsIgnoreCase(request.getStatus())) {
            return request;
        }

        if (!"ACCEPTED".equalsIgnoreCase(request.getStatus())) {
            throw new RuntimeException(
                    "Screening must be accepted before starting");
        }

        if (request.getPatient() == null) {
            request.setPatient(getOrCreatePatient(request.getCitizen(), asha));
        }

        request.setStatus("IN_PROGRESS");
        request.setStartedAt(LocalDateTime.now());

        ScreeningRequest saved = screeningRequestRepository.save(request);

        try {
            notificationService.notifyUser(
                    request.getCitizen(),
                    "Screening Started",
                    "Your ASHA worker has started your health screening.",
                    "SCREENING_STARTED",
                    request.getPatient().getId());
        } catch (Exception exception) {
            exception.printStackTrace();
        }

        return saved;
    }

    // =========================================================
    // ASHA - ASSIGNED REQUESTS
    // =========================================================

    @Transactional
    public List<ScreeningRequest> assignedRequests() {
        User asha = getCurrentUser();

        if (!"ASHA".equalsIgnoreCase(asha.getRole())) {
            throw new RuntimeException(
                    "Only ASHA can view assigned requests");
        }

        List<ScreeningRequest> requests =
                screeningRequestRepository.findByAsha(asha);

        // Repair older requests missing the patient relationship.
        for (ScreeningRequest request : requests) {
            if (request.getPatient() == null
                    && request.getCitizen() != null) {

                Patient patient =
                        getOrCreatePatient(request.getCitizen(), asha);

                request.setPatient(patient);
                screeningRequestRepository.save(request);
            }
        }

        return requests;
    }

    // =========================================================
    // ASHA - COMPLETE SCREENING
    // =========================================================

    @Transactional
    public ScreeningRequest completeScreening(Long id) {
        User asha = getCurrentUser();

        if (!"ASHA".equalsIgnoreCase(asha.getRole())) {
            throw new RuntimeException(
                    "Only ASHA can complete screening");
        }

        ScreeningRequest request = screeningRequestRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Screening request not found"));

        if (request.getAsha() == null
                || !Objects.equals(request.getAsha().getId(), asha.getId())) {
            throw new RuntimeException(
                    "This screening request is not assigned to you");
        }

        if (!"IN_PROGRESS".equalsIgnoreCase(request.getStatus())) {
            throw new RuntimeException(
                    "Only an in-progress screening can be completed");
        }

        if (request.getPatient() == null) {
            request.setPatient(getOrCreatePatient(request.getCitizen(), asha));
        }

        request.setStatus("COMPLETED");
        request.setCompletedAt(LocalDateTime.now());

        ScreeningRequest saved = screeningRequestRepository.save(request);

        try {
            notificationService.notifyUser(
                    request.getCitizen(),
                    "Screening Completed",
                    "Your assisted health screening has been completed.",
                    "SCREENING_COMPLETED",
                    request.getPatient().getId());
        } catch (Exception exception) {
            exception.printStackTrace();
        }

        return saved;
    }

    // =========================================================
    // ASHA - CANCEL A COMPLETED SCREENING REQUEST
    // Required by ScreeningRequestController
    // =========================================================

    @Transactional
    public ScreeningRequest cancelCompletedRequest(Long id) {
        User asha = getCurrentUser();

        if (!"ASHA".equalsIgnoreCase(asha.getRole())) {
            throw new RuntimeException(
                    "Only ASHA can cancel a completed screening request");
        }

        ScreeningRequest request = screeningRequestRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Screening request not found"));

        if (request.getAsha() == null
                || !Objects.equals(request.getAsha().getId(), asha.getId())) {
            throw new RuntimeException(
                    "This screening request is not assigned to you");
        }

        if (!"COMPLETED".equalsIgnoreCase(request.getStatus())) {
            throw new RuntimeException(
                    "Only a completed screening request can be cancelled");
        }

        request.setStatus("CANCELLED");

        ScreeningRequest saved = screeningRequestRepository.save(request);

        try {
            notificationService.notifyUser(
                    request.getCitizen(),
                    "Screening Request Cancelled",
                    "Your completed screening request has been marked as cancelled. "
                            + "Please contact your ASHA worker if you need clarification.",
                    "SCREENING_CANCELLED",
                    request.getPatient() != null
                            ? request.getPatient().getId()
                            : null);
        } catch (Exception exception) {
            exception.printStackTrace();
        }

        return saved;
    }
}
