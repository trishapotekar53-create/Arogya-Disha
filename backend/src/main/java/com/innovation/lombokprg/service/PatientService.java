package com.innovation.lombokprg.service;

import java.util.List;

import com.innovation.lombokprg.model.Patient;
import com.innovation.lombokprg.model.User;
import java.util.Optional;



public interface PatientService {

    Patient insert(Patient patient);

    List<Patient> getAll();

    Patient search(Long id);

    Patient update(Patient patient);

    void delete(Long id);

    Patient ensureForCitizen(User citizen, User asha);

    Patient createAssistedCitizen(User citizen, User asha);
    Optional<Patient> findByUser(User user);
}