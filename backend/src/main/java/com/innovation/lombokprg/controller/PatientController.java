package com.innovation.lombokprg.controller;

import com.innovation.lombokprg.model.Patient;
import com.innovation.lombokprg.model.User;
import com.innovation.lombokprg.service.CurrentUserService;
import com.innovation.lombokprg.service.PatientService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "http://localhost:3000")
public class PatientController {

    @Autowired
    private PatientService patientService;

    @Autowired
    private CurrentUserService currentUserService;


    // Get all patients
    @GetMapping("/patients")
    public List<Patient> getAll() {
        return patientService.getAll();
    }


    // Get or create Patient profile for logged-in citizen
    @GetMapping("/patients/me")
    public ResponseEntity<Patient> getMyPatientProfile() {

        User currentUser = currentUserService.requireUser();

        Patient patient = patientService
                .findByUser(currentUser)
                .orElseGet(() -> {

                    Patient newPatient = new Patient();

                    // Basic patient information
                    newPatient.setPatientName(
                            currentUser.getFullName() != null
                                    ? currentUser.getFullName()
                                    : currentUser.getUsername()
                    );

                    newPatient.setAge(
                            currentUser.getAge() != null
                                    ? currentUser.getAge()
                                    : 0
                    );

                    newPatient.setGender(
                            currentUser.getGender() != null
                                    ? currentUser.getGender()
                                    : "Not Specified"
                    );

                    newPatient.setBloodGroup(
                            currentUser.getBloodGroup() != null
                                    ? currentUser.getBloodGroup()
                                    : "Unknown"
                    );

                    // Required patient fields
                    newPatient.setDisease("Not Specified");
                    newPatient.setSeverity("LOW");
                    newPatient.setStatus("ACTIVE");

                    // Contact/location information
                    newPatient.setPhone(currentUser.getPhone());
                    newPatient.setVillage(currentUser.getVillage());
                    newPatient.setTaluka(currentUser.getTaluka());
                    newPatient.setDistrict(currentUser.getDistrict());

                    // Relationships
                    newPatient.setUser(currentUser);
                    newPatient.setCreatedBy(currentUser);

                    return patientService.insert(newPatient);
                });

        return ResponseEntity.ok(patient);
    }


    // Get patient by ID
    @GetMapping("/patients/{id}")
    public ResponseEntity<Patient> search(@PathVariable Long id) {

        Patient patient = patientService
                .getAll()
                .stream()
                .filter(p ->
                        p.getId() != null &&
                        p.getId().equals(id)
                )
                .findFirst()
                .orElseThrow(() ->
                        new RuntimeException(
                                "Patient not found with id: " + id
                        )
                );

        return ResponseEntity.ok(patient);
    }
}