package com.innovation.lombokprg.service;

import java.util.List;

import com.innovation.lombokprg.model.Patient;
import com.innovation.lombokprg.model.Referral;


public interface ReferralService {

    Referral insert(Referral referral);

    List<Referral> getAll();

    Referral search(Long id);

    Referral update(Referral referral);

    void delete(Long id);

    List<Referral> getByPatient(Patient patient);
}