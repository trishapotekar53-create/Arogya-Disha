package com.innovation.lombokprg.config;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import com.innovation.lombokprg.model.Appointment;
import com.innovation.lombokprg.model.CareStatus;
import com.innovation.lombokprg.model.FollowUp;
import com.innovation.lombokprg.model.HealthScreening;
import com.innovation.lombokprg.model.Hospital;
import com.innovation.lombokprg.model.HospitalResource;
import com.innovation.lombokprg.model.Patient;
import com.innovation.lombokprg.model.Referral;
import com.innovation.lombokprg.model.User;
import com.innovation.lombokprg.repository.AppointmentRepository;
import com.innovation.lombokprg.repository.FollowUpRepository;
import com.innovation.lombokprg.repository.HealthScreeningRepository;
import com.innovation.lombokprg.repository.HospitalRepository;
import com.innovation.lombokprg.repository.HospitalResourceRepository;
import com.innovation.lombokprg.repository.PatientRepository;
import com.innovation.lombokprg.repository.ReferralRepository;
import com.innovation.lombokprg.repository.UserRepository;

@Component
public class DemoDataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final HospitalRepository hospitalRepository;
    private final HospitalResourceRepository resourceRepository;
    private final PatientRepository patientRepository;
    private final HealthScreeningRepository screeningRepository;
    private final ReferralRepository referralRepository;
    private final AppointmentRepository appointmentRepository;
    private final FollowUpRepository followUpRepository;

    public DemoDataSeeder(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            HospitalRepository hospitalRepository,
            HospitalResourceRepository resourceRepository,
            PatientRepository patientRepository,
            HealthScreeningRepository screeningRepository,
            ReferralRepository referralRepository,
            AppointmentRepository appointmentRepository,
            FollowUpRepository followUpRepository) {

        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.hospitalRepository = hospitalRepository;
        this.resourceRepository = resourceRepository;
        this.patientRepository = patientRepository;
        this.screeningRepository = screeningRepository;
        this.referralRepository = referralRepository;
        this.appointmentRepository = appointmentRepository;
        this.followUpRepository = followUpRepository;
    }

    @Override
    public void run(String... args) {

        User admin = ensureUser(
                "admin",
                "Admin@123",
                "ADMIN",
                "MahaCare Admin",
                "Satara");

        User asha = ensureUser(
                "asha1",
                "Asha@123",
                "ASHA",
                "Sunita Patil",
                "Phaltan");

        User meena = ensureUser(
                "meena",
                "Citizen@123",
                "CITIZEN",
                "Meena Jadhav",
                "Phaltan");

        User ramesh = ensureUser(
                "ramesh",
                "Citizen@123",
                "CITIZEN",
                "Ramesh More",
                "Phaltan");

        User sita = ensureUser(
                "sita",
                "Citizen@123",
                "CITIZEN",
                "Sita Shinde",
                "Phaltan");

        User anil = ensureUser(
                "anil",
                "Citizen@123",
                "CITIZEN",
                "Anil Kale",
                "Phaltan");

        Hospital phc = ensureHospital(
                "Phaltan PHC",
                "PHC",
                "PHC",
                false,
                false,
                "general,anc,opd",
                "General Medicine",
                false,
                8);

        Hospital chc = ensureHospital(
                "Phaltan CHC",
                "CHC",
                "CHC",
                true,
                true,
                "general,emergency,observation,oxygen",
                "General, Pediatrics",
                true,
                7);

        Hospital rural = ensureHospital(
                "Khandala Rural Hospital",
                "Rural Hospital",
                "RURAL_HOSPITAL",
                true,
                true,
                "general,emergency,inpatient,oxygen",
                "Medicine, OBGYN",
                true,
                6);

        Hospital district = ensureHospital(
                "Satara District Hospital",
                "District Hospital",
                "DISTRICT_HOSPITAL",
                true,
                true,
                "general,emergency,icu,specialist,oxygen,ambulance",
                "Medicine, Cardiology, OBGYN, Pediatrics",
                true,
                5);

        Hospital college = ensureHospital(
                "Government Medical College Satara",
                "Medical College",
                "MEDICAL_COLLEGE",
                true,
                true,
                "general,emergency,icu,specialist,oxygen,ambulance,trauma",
                "All specialties",
                true,
                4);

        ensureResource(phc, 12, 6, 0, 0, 4, 1, 4, 3);
        ensureResource(chc, 40, 18, 2, 1, 10, 2, 12, 8);
        ensureResource(rural, 60, 22, 4, 2, 16, 3, 18, 10);
        ensureResource(district, 180, 54, 16, 8, 40, 6, 40, 24);
        ensureResource(college, 320, 90, 28, 14, 60, 8, 80, 40);

        Patient pMeena = ensurePatient(meena, asha, 28, "F");
        Patient pRamesh = ensurePatient(ramesh, asha, 54, "M");
        Patient pSita = ensurePatient(sita, asha, 32, "F");
        Patient pAnil = ensurePatient(anil, asha, 41, "M");

        if (screeningRepository.count() == 0) {

            HealthScreening low = screening(
                    pAnil,
                    asha,
                    36.8,
                    118,
                    76,
                    "Mild cough",
                    false,
                    false,
                    false,
                    false,
                    CareStatus.RISK_LOW,
                    18,
                    "Home care and ASHA follow-up may be sufficient.",
                    phc);

            HealthScreening medium = screening(
                    pRamesh,
                    asha,
                    38.4,
                    148,
                    92,
                    "Fever and weakness",
                    false,
                    false,
                    true,
                    true,
                    CareStatus.RISK_MEDIUM,
                    44,
                    "Visit a PHC or CHC for timely clinical assessment.",
                    chc);

            HealthScreening high = screening(
                    pMeena,
                    asha,
                    39.6,
                    88,
                    58,
                    "High fever, breathing difficulty",
                    true,
                    false,
                    true,
                    true,
                    CareStatus.RISK_HIGH,
                    78,
                    "Seek medical consultation at an appropriate higher-level facility.",
                    district);

            HealthScreening emergency = screening(
                    pSita,
                    asha,
                    39.2,
                    170,
                    110,
                    "Chest pain and breathlessness",
                    true,
                    true,
                    true,
                    true,
                    CareStatus.RISK_EMERGENCY,
                    91,
                    "Seek emergency care immediately at a higher-level facility.",
                    college);

            Referral sitaRef = referral(
                    pSita,
                    phc,
                    college,
                    asha,
                    emergency,
                    "Emergency chest pain and breathing difficulty");

            Appointment sitaAppt = appointment(
                    pSita,
                    college,
                    sitaRef,
                    emergency,
                    asha,
                    LocalDate.now().minusDays(1),
                    CareStatus.APPT_CONFIRMED);

            sitaRef.setAppointment(sitaAppt);
            sitaRef.setReferralStatus(CareStatus.REF_CONSULTATION_COMPLETED);
            referralRepository.save(sitaRef);

            FollowUp overdue = new FollowUp();

            overdue.setPatient(pSita);
            overdue.setReferral(sitaRef);
            overdue.setAppointment(sitaAppt);
            overdue.setDueDate(LocalDate.now().minusDays(3));
            overdue.setFollowUpType("Post-emergency review");
            overdue.setNotes("ASHA home visit after emergency consultation");
            overdue.setStatus(CareStatus.FOLLOW_PENDING);
            overdue.setCreatedBy(asha);
            overdue.setCreatedAt(LocalDateTime.now().minusDays(4));

            followUpRepository.save(overdue);

            Referral rameshRef = referral(
                    pRamesh,
                    phc,
                    chc,
                    asha,
                    medium,
                    "Persistent fever needs CHC review");

            rameshRef.setReferralStatus(CareStatus.REF_ACCEPTED);
            referralRepository.save(rameshRef);

            appointment(
                    pRamesh,
                    chc,
                    rameshRef,
                    medium,
                    asha,
                    LocalDate.now().plusDays(1),
                    CareStatus.APPT_PENDING);

            screeningRepository.saveAll(
                    List.of(low, medium, high, emergency));
        }

        // Keep reference to admin to ensure it is created.
        admin.getFullName();
    }

    private User ensureUser(
            String username,
            String password,
            String role,
            String fullName,
            String taluka) {

        return userRepository.findByUsername(username).orElseGet(() -> {

            User user = new User();

            user.setUsername(username);
            user.setPassword(passwordEncoder.encode(password));
            user.setRole(role);
            user.setFullName(fullName);

            user.setTaluka(taluka);
            user.setDistrict("Satara");
            user.setVillage("Sakharwadi");

            user.setPhone("9876500000");
            user.setAge(34);

            user.setGender("F");

            if ("meena".equals(username) || "sita".equals(username)) {
                user.setGender("F");
            } else if ("ramesh".equals(username)
                    || "anil".equals(username)
                    || "admin".equals(username)) {
                user.setGender("M");
            }

            return userRepository.save(user);
        });
    }

    private Hospital ensureHospital(
            String name,
            String type,
            String level,
            boolean emergency,
            boolean specialist,
            String services,
            String specialties,
            boolean oxygen,
            int unused) {

        return hospitalRepository.findByHospitalName(name).orElseGet(() -> {

            Hospital hospital = new Hospital();

            hospital.setHospitalName(name);
            hospital.setVillage("Sakharwadi");
            hospital.setTaluka("Phaltan");
            hospital.setDistrict("Satara");
            hospital.setContactNumber("02166-24000" + unused);

            hospital.setHospitalType(type);
            hospital.setEmergencyAvailable(emergency);
            hospital.setFacilityLevel(level);

            hospital.setAvailableServices(services);
            hospital.setSpecialties(specialties);

            hospital.setSpecialistAvailable(specialist);
            hospital.setOxygenSupport(oxygen);
            hospital.setAmbulanceSupport(emergency);

            return hospitalRepository.save(hospital);
        });
    }

    private void ensureResource(
            Hospital hospital,
            int beds,
            int availBeds,
            int icu,
            int availIcu,
            int oxygen,
            int ambulances,
            int blood,
            int doctors) {

        resourceRepository.findByHospital(hospital).orElseGet(() -> {

            HospitalResource resource = new HospitalResource();

            resource.setHospital(hospital);

            resource.setTotalBeds(beds);
            resource.setAvailableBeds(availBeds);

            resource.setTotalICUBeds(icu);
            resource.setAvailableICUBeds(availIcu);

            resource.setOxygenCylinders(oxygen);
            resource.setAmbulances(ambulances);
            resource.setBloodUnits(blood);
            resource.setAvailableDoctors(doctors);

            resource.setLastUpdated(LocalDateTime.now());

            return resourceRepository.save(resource);
        });
    }

    private Patient ensurePatient(
            User citizen,
            User asha,
            int age,
            String gender) {

        return patientRepository.findByUser(citizen).orElseGet(() -> {

            Patient patient = new Patient();

            patient.setPatientName(citizen.getFullName());
            patient.setAge(age);
            patient.setGender(gender);
            patient.setBloodGroup("O+");
            patient.setPhone(citizen.getPhone());

            patient.setVillage(citizen.getVillage());
            patient.setTaluka(citizen.getTaluka());
            patient.setDistrict(citizen.getDistrict());

            patient.setStatus("ACTIVE");

            /*
             * Existing database schema requires these values.
             * These are demo patients and they have not been clinically
             * diagnosed yet.
             */
            patient.setDisease("Not Diagnosed");
            patient.setSeverity("LOW");

            patient.setUser(citizen);
            patient.setAssignedAsha(asha);
            patient.setCreatedBy(asha);

            patient.setAdmissionDate(
                    LocalDateTime.now().minusDays(8));

            return patientRepository.save(patient);
        });
    }

    private HealthScreening screening(
            Patient patient,
            User asha,
            double temp,
            int sys,
            int dia,
            String symptoms,
            boolean breathing,
            boolean chest,
            boolean weak,
            boolean fever,
            String level,
            double score,
            String rec,
            Hospital recommended) {

        HealthScreening screening = new HealthScreening();

        screening.setPatient(patient);
        screening.setAge(patient.getAge());
        screening.setGender(patient.getGender());

        screening.setTemperature(temp);
        screening.setSystolicBp(sys);
        screening.setDiastolicBp(dia);

        screening.setSymptoms(symptoms);
        screening.setSymptomDurationHours(36);

        screening.setBreathingDifficulty(breathing);
        screening.setChestPain(chest);
        screening.setSevereWeakness(weak);
        screening.setHighFever(fever);
        screening.setPregnancyRelatedConcern(false);

        screening.setScreeningDate(
                LocalDateTime.now().minusHours(6));

        screening.setCreatedBy(asha);

        screening.setRiskScore(score);
        screening.setRiskLevel(level);
        screening.setRecommendation(rec);

        screening.setContributingFactors(symptoms);
        screening.setPredictionSource("local-explainable-model");

        screening.setRecommendedHospital(recommended);

        return screeningRepository.save(screening);
    }

    private Referral referral(
            Patient patient,
            Hospital from,
            Hospital to,
            User asha,
            HealthScreening screening,
            String reason) {

        Referral referral = new Referral();

        referral.setPatient(patient);
        referral.setFromHospital(from);
        referral.setToHospital(to);

        referral.setReason(reason);

        referral.setReferralStatus(CareStatus.REF_CREATED);

        referral.setReferralTime(
                LocalDateTime.now().minusHours(5));

        referral.setStatusUpdatedAt(
                LocalDateTime.now().minusHours(4));

        referral.setScreening(screening);
        referral.setCreatedBy(asha);

        return referralRepository.save(referral);
    }

    private Appointment appointment(
            Patient patient,
            Hospital hospital,
            Referral referral,
            HealthScreening screening,
            User asha,
            LocalDate date,
            String status) {

        Appointment appointment = new Appointment();

        appointment.setUsername(
                patient.getUser().getUsername());

        appointment.setCitizen(patient.getUser());
        appointment.setPatient(patient);
        appointment.setHospital(hospital);
        appointment.setReferral(referral);
        appointment.setScreening(screening);

        appointment.setAppdate(date);
        appointment.setApptime(
                LocalTime.of(10, 30));

        appointment.setComplaints(
                screening.getSymptoms());

        appointment.setStatus(status);

        appointment.setCreatedAt(
                LocalDateTime.now().minusHours(3));

        return appointmentRepository.save(appointment);
    }
}