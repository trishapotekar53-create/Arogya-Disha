package com.innovation.lombokprg.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.innovation.lombokprg.exception.ForbiddenException;
import com.innovation.lombokprg.model.Patient;
import com.innovation.lombokprg.model.User;
import com.innovation.lombokprg.repository.PatientRepository;

@Service
public class PatientAccessService {

    @Autowired
    private PatientRepository patientRepository;

    public boolean canAccess(User actor, Patient patient) {
        if (actor == null || patient == null) {
            return false;
        }
        if ("ADMIN".equalsIgnoreCase(actor.getRole())) {
            return true;
        }
        if ("ASHA".equalsIgnoreCase(actor.getRole())) {
            Long ashaId = actor.getId();
            return (patient.getAssignedAsha() != null && ashaId.equals(patient.getAssignedAsha().getId()))
                    || (patient.getCreatedBy() != null && ashaId.equals(patient.getCreatedBy().getId()));
        }
        return patient.getUser() != null && actor.getId().equals(patient.getUser().getId());
    }

    public void assertAccess(User actor, Patient patient) {
        if (!canAccess(actor, patient)) {
            throw new ForbiddenException("You cannot access this patient's data");
        }
    }

    public List<Patient> visiblePatients(User actor) {
        if ("ADMIN".equalsIgnoreCase(actor.getRole())) {
            return patientRepository.findAll();
        }
        if ("ASHA".equalsIgnoreCase(actor.getRole())) {
            return patientRepository.findByAssignedAshaOrCreatedBy(actor, actor);
        }
        return patientRepository.findByUser(actor).map(List::of).orElse(List.of());
    }
}
