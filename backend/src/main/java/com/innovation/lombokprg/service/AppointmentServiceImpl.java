package com.innovation.lombokprg.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.innovation.lombokprg.model.Appointment;
import com.innovation.lombokprg.repository.AppointmentRepository;

@Service
@Transactional
public class AppointmentServiceImpl implements AppointmentService {

    private final AppointmentRepository appRepo;

    public AppointmentServiceImpl(AppointmentRepository appRepo) {
        this.appRepo = appRepo;
    }

    @Override
    public Appointment insert(Appointment ap) {
        return appRepo.save(ap);
    }

    @Override
    @Transactional(readOnly = true)
    public Appointment search(Long apid) {
        return appRepo.findById(apid).orElse(null);
    }

    @Override
    public void delete(Long apid) {
        appRepo.deleteById(apid);
    }

    @Override
    public Appointment update(Appointment ap) {
        if (ap == null || ap.getAppid() == null) {
            return null;
        }

        Appointment apold = appRepo.findById(ap.getAppid()).orElse(null);

        if (apold == null) {
            return null;
        }

        apold.setAppdate(ap.getAppdate());
        apold.setApptime(ap.getApptime());
        apold.setComplaints(ap.getComplaints());

        apold.setStatus(
            com.innovation.lombokprg.model.CareStatus
                .normalizeAppointment(ap.getStatus())
        );

        apold.setHospital(ap.getHospital());
        apold.setPatient(ap.getPatient());

        return appRepo.save(apold);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Appointment> getAll() {
        return appRepo.findAll();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Appointment> userappointments(String uname) {
        return appRepo.findAllByUsername(uname);
    }
}