package com.innovation.lombokprg.service;

import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.innovation.lombokprg.model.Hospital;
import com.innovation.lombokprg.model.HospitalResource;
import com.innovation.lombokprg.repository.AppointmentRepository;
import com.innovation.lombokprg.repository.HealthScreeningRepository;
import com.innovation.lombokprg.repository.HospitalRepository;
import com.innovation.lombokprg.repository.HospitalResourceRepository;
import com.innovation.lombokprg.repository.PatientRepository;
import com.innovation.lombokprg.repository.ReferralRepository;

@Service
public class HospitalServiceImpl implements HospitalService {

    @Autowired
    private HospitalRepository hospitalRepository;

    @Autowired
    private HospitalResourceRepository hospitalResourceRepository;

    @Autowired
    private PatientRepository patientRepository;

    @Autowired
    private AppointmentRepository appointmentRepository;

    @Autowired
    private ReferralRepository referralRepository;

    @Autowired
    private HealthScreeningRepository healthScreeningRepository;

    @Override
    public Hospital insert(Hospital hospital) {
        return hospitalRepository.save(hospital);
    }

    @Override
    public List<Hospital> getAll() {
        return hospitalRepository.findAll();
    }

    @Override
    public Hospital search(Long id) {
        return hospitalRepository.findById(id)
                .orElseThrow(() -> new RuntimeException(
                        "Hospital not found with id: " + id));
    }

    @Override
    @Transactional
    public void delete(Long id) {

        Hospital hospital = hospitalRepository.findById(id)
                .orElseThrow(() -> new RuntimeException(
                        "Hospital not found with id: " + id));

        /*
         * Step 1:
         * Remove the operational resource record.
         */
        Optional<HospitalResource> resource =
                hospitalResourceRepository.findByHospital(hospital);

        resource.ifPresent(hospitalResourceRepository::delete);

        /*
         * Step 2:
         * Preserve patient history but remove the hospital reference.
         */
        patientRepository.clearHospitalReference(id);

        /*
         * Step 3:
         * Preserve appointment history but remove the hospital reference.
         */
        appointmentRepository.clearHospitalReference(id);

        /*
         * Step 4:
         * Preserve referral history but remove both hospital references.
         */
        referralRepository.clearFromHospitalReference(id);
        referralRepository.clearToHospitalReference(id);

        /*
         * Step 5:
         * Preserve screening history but remove recommended hospital.
         */
        healthScreeningRepository.clearRecommendedHospitalReference(id);

        /*
         * Step 6:
         * Delete the hospital after all references are cleared.
         */
        hospitalRepository.delete(hospital);

        /*
         * Force SQL execution inside this transaction.
         */
        hospitalRepository.flush();
    }

    @Override
    public Hospital update(Hospital hospital) {

        Hospital existingHospital = hospitalRepository.findById(hospital.getId())
                .orElseThrow(() -> new RuntimeException(
                        "Hospital not found with id: " + hospital.getId()));

        existingHospital.setHospitalName(hospital.getHospitalName());
        existingHospital.setVillage(hospital.getVillage());
        existingHospital.setTaluka(hospital.getTaluka());
        existingHospital.setDistrict(hospital.getDistrict());
        existingHospital.setContactNumber(hospital.getContactNumber());
        existingHospital.setHospitalType(hospital.getHospitalType());

        existingHospital.setEmergencyAvailable(
                hospital.getEmergencyAvailable());

        existingHospital.setFacilityLevel(
                hospital.getFacilityLevel());

        existingHospital.setAvailableServices(
                hospital.getAvailableServices());

        existingHospital.setSpecialties(
                hospital.getSpecialties());

        existingHospital.setSpecialistAvailable(
                hospital.getSpecialistAvailable());

        existingHospital.setOxygenSupport(
                hospital.getOxygenSupport());

        existingHospital.setAmbulanceSupport(
                hospital.getAmbulanceSupport());

        existingHospital.setLatitude(hospital.getLatitude());
        existingHospital.setLongitude(hospital.getLongitude());

        return hospitalRepository.save(existingHospital);
    }
}