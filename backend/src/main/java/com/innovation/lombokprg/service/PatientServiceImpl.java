package com.innovation.lombokprg.service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.innovation.lombokprg.model.Patient;
import com.innovation.lombokprg.model.User;
import com.innovation.lombokprg.repository.PatientRepository;
import java.util.Optional;


@Service
public class PatientServiceImpl implements PatientService {

    @Autowired
    private PatientRepository patientRepo;

    @Override
    public Patient insert(Patient patient) {
        patient.setAdmissionDate(LocalDateTime.now());
        return patientRepo.save(patient);
    }

    @Override
    public List<Patient> getAll() {
        return patientRepo.findAll();
    }

    @Override
    public Patient search(Long id) {
        return patientRepo.findById(id).orElse(null);
    }

    @Override
    public Patient update(Patient patient) {
        Patient p = patientRepo.findById(patient.getId()).orElse(null);
        if (p != null) {
            p.setPatientName(patient.getPatientName());
            p.setAge(patient.getAge());
            p.setGender(patient.getGender());
            p.setBloodGroup(patient.getBloodGroup());
            p.setDisease(patient.getDisease());
            p.setSeverity(patient.getSeverity());
            p.setStatus(patient.getStatus());
            p.setHospital(patient.getHospital());
            p.setPhone(patient.getPhone());
            p.setVillage(patient.getVillage());
            p.setTaluka(patient.getTaluka());
            p.setDistrict(patient.getDistrict());
            if (patient.getAssignedAsha() != null) {
                p.setAssignedAsha(patient.getAssignedAsha());
            }
            return patientRepo.save(p);
        }
        return null;
    }

    @Override
    public void delete(Long id) {
        patientRepo.deleteById(id);
    }

    @Override
    public Patient ensureForCitizen(User citizen, User asha) {
        return patientRepo.findByUser(citizen).orElseGet(() -> createAssistedCitizen(citizen, asha));
    }

    @Override
    public Patient createAssistedCitizen(User citizen, User asha) {
        Patient patient = new Patient();
        patient.setPatientName(citizen.getFullName() != null ? citizen.getFullName() : citizen.getUsername());
        patient.setAge(citizen.getAge());
        patient.setGender(citizen.getGender());
        patient.setBloodGroup(citizen.getBloodGroup() != null ? citizen.getBloodGroup() : "Unknown");
        patient.setPhone(citizen.getPhone());
        patient.setVillage(citizen.getVillage());
        patient.setTaluka(citizen.getTaluka());
        patient.setDistrict(citizen.getDistrict());
        patient.setStatus("ACTIVE");
        patient.setUser(citizen);
        patient.setAssignedAsha(asha);
        patient.setCreatedBy(asha != null ? asha : citizen);
        patient.setAdmissionDate(LocalDateTime.now());
        return patientRepo.save(patient);
    }
    @Override
public Optional<Patient> findByUser(User user) {
    return patientRepo.findByUser(user);
}
}
