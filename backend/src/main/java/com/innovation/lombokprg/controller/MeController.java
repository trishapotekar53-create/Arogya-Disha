package com.innovation.lombokprg.controller;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.innovation.lombokprg.exception.ForbiddenException;
import com.innovation.lombokprg.model.AppNotification;
import com.innovation.lombokprg.model.Patient;
import com.innovation.lombokprg.model.User;
import com.innovation.lombokprg.repository.AppNotificationRepository;
import com.innovation.lombokprg.repository.UserRepository;
import com.innovation.lombokprg.service.CurrentUserService;
import com.innovation.lombokprg.service.DashboardService;
import com.innovation.lombokprg.service.PatientService;

@RestController
@RequestMapping("/api/me")
public class MeController {

    @Autowired
    private CurrentUserService currentUserService;

    @Autowired
    private PatientService patientService;

    @Autowired
    private DashboardService dashboardService;

    @Autowired
    private AppNotificationRepository notificationRepository;

    @Autowired
    private UserRepository userRepository;

    // =========================
    // GET CURRENT PATIENT
    // =========================
    @GetMapping("/patient")
    public Patient myPatient() {

        User user = currentUserService.requireUser();

        return patientService.ensureForCitizen(user, user);
    }

    // =========================
    // GET DASHBOARD
    // =========================
    @GetMapping("/dashboard")
    public Map<String, Object> dashboard() {

        return dashboardService.citizenDashboard(
                currentUserService.requireUser()
        );
    }

    // =========================
    // UPDATE CURRENT PROFILE
    // =========================
    @PutMapping("/profile")
    public Patient updateProfile(@RequestBody Map<String, Object> body) {

        User currentUser = currentUserService.requireUser();

        // -------------------------
        // Update USER information
        // -------------------------

        if (body.containsKey("fullName")) {
            currentUser.setFullName(
                    body.get("fullName") != null
                            ? body.get("fullName").toString().trim()
                            : null
            );
        }

        if (body.containsKey("email")) {
            currentUser.setEmail(
                    body.get("email") != null
                            ? body.get("email").toString().trim()
                            : null
            );
        }

        if (body.containsKey("phone")) {
            currentUser.setPhone(
                    body.get("phone") != null
                            ? body.get("phone").toString().trim()
                            : null
            );
        }

        if (body.containsKey("gender")) {
            currentUser.setGender(
                    body.get("gender") != null
                            ? body.get("gender").toString().trim()
                            : null
            );
        }

        if (body.containsKey("bloodGroup")) {
            currentUser.setBloodGroup(
                    body.get("bloodGroup") != null
                            ? body.get("bloodGroup").toString().trim()
                            : null
            );
        }

        if (body.containsKey("age")) {
            Object ageValue = body.get("age");

            if (ageValue != null && !ageValue.toString().trim().isEmpty()) {
                currentUser.setAge(
                        Integer.parseInt(ageValue.toString())
                );
            }
        }

        if (body.containsKey("address")) {
            currentUser.setAddress(
                    body.get("address") != null
                            ? body.get("address").toString().trim()
                            : null
            );
        }

        if (body.containsKey("village")) {
            currentUser.setVillage(
                    body.get("village") != null
                            ? body.get("village").toString().trim()
                            : null
            );
        }

        if (body.containsKey("taluka")) {
            currentUser.setTaluka(
                    body.get("taluka") != null
                            ? body.get("taluka").toString().trim()
                            : null
            );
        }

        if (body.containsKey("district")) {
            currentUser.setDistrict(
                    body.get("district") != null
                            ? body.get("district").toString().trim()
                            : null
            );
        }

        User savedUser = userRepository.save(currentUser);

        // -------------------------
        // Update linked Patient
        // -------------------------

        Patient patient = patientService
                .findByUser(savedUser)
                .orElseGet(() ->
                        patientService.ensureForCitizen(savedUser, savedUser)
                );

        patient.setPatientName(
                savedUser.getFullName() != null
                        && !savedUser.getFullName().isBlank()
                        ? savedUser.getFullName()
                        : savedUser.getUsername()
        );

        patient.setAge(savedUser.getAge());
        patient.setGender(savedUser.getGender());
        patient.setBloodGroup(savedUser.getBloodGroup());
        patient.setPhone(savedUser.getPhone());
        patient.setVillage(savedUser.getVillage());
        patient.setTaluka(savedUser.getTaluka());
        patient.setDistrict(savedUser.getDistrict());

        return patientService.update(patient);
    }

    // =========================
    // NOTIFICATIONS
    // =========================
    @GetMapping("/notifications")
    public List<AppNotification> notifications() {

        return notificationRepository
                .findByUserOrderByCreatedAtDesc(
                        currentUserService.requireUser()
                );
    }

    // =========================
    // MARK NOTIFICATION READ
    // =========================
    @PutMapping("/notifications/{id}/read")
    public AppNotification markRead(@PathVariable Long id) {

        User user = currentUserService.requireUser();

        AppNotification notification =
                notificationRepository.findById(id).orElseThrow();

        if (!notification.getUser().getId().equals(user.getId())) {
            throw new ForbiddenException(
                    "Cannot update another user's alert"
            );
        }

        notification.setReadFlag(true);

        return notificationRepository.save(notification);
    }
}