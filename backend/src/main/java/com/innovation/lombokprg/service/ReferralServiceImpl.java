package com.innovation.lombokprg.service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.innovation.lombokprg.model.Patient;
import com.innovation.lombokprg.model.Referral;
import com.innovation.lombokprg.repository.ReferralRepository;

@Service
public class ReferralServiceImpl implements ReferralService {

    @Autowired
    private ReferralRepository referralRepo;

    @Override
    public Referral insert(Referral referral) {

        referral.setReferralTime(LocalDateTime.now());
        referral.setStatusUpdatedAt(LocalDateTime.now());

        return referralRepo.save(referral);
    }

    @Override
    public List<Referral> getAll() {

        return referralRepo.findAll();
    }

    @Override
    public Referral search(Long id) {

        return referralRepo.findById(id).orElse(null);
    }

    @Override
    public Referral update(Referral referral) {

        Referral r = referralRepo.findById(referral.getId()).orElse(null);

        if (r != null) {

            if (referral.getPatient() != null) {
                r.setPatient(referral.getPatient());
            }

            if (referral.getFromHospital() != null) {
                r.setFromHospital(referral.getFromHospital());
            }

            if (referral.getToHospital() != null) {
                r.setToHospital(referral.getToHospital());
            }

            if (referral.getReason() != null) {
                r.setReason(referral.getReason());
            }

            if (referral.getReferralStatus() != null) {
                r.setReferralStatus(referral.getReferralStatus());
                r.setStatusUpdatedAt(LocalDateTime.now());
            }

            if (referral.getNotes() != null) {
                r.setNotes(referral.getNotes());
            }

            return referralRepo.save(r);
        }

        return null;
    }

    @Override
    public void delete(Long id) {

        referralRepo.deleteById(id);
    }

    @Override
    public List<Referral> getByPatient(Patient patient) {

        if (patient == null) {
            return List.of();
        }

        return referralRepo.findByPatientOrderByReferralTimeDesc(patient);
    }
}