package com.innovation.lombokprg.controller;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.innovation.lombokprg.dto.UserDto;
import com.innovation.lombokprg.model.Patient;
import com.innovation.lombokprg.model.User;
import com.innovation.lombokprg.repository.PatientRepository;
import com.innovation.lombokprg.service.CurrentUserService;
import com.innovation.lombokprg.service.DashboardService;
import com.innovation.lombokprg.service.PatientAccessService;
import com.innovation.lombokprg.service.PatientService;
import com.innovation.lombokprg.service.UserService;

@RestController
@RequestMapping("/api/asha")
public class AshaController {

    @Autowired
    private CurrentUserService currentUserService;

    @Autowired
    private UserService userService;

    @Autowired
    private PatientService patientService;

    @Autowired
    private PatientAccessService patientAccessService;

    @Autowired
    private PatientRepository patientRepository;

    @Autowired
    private DashboardService dashboardService;

    @PostMapping("/citizens")
    public Patient registerCitizen(@RequestBody UserDto dto) {
        User asha = currentUserService.requireUser();
        User citizen = userService.registerCitizenByAsha(dto, asha);
        return patientService.createAssistedCitizen(citizen, asha);
    }

    @GetMapping("/citizens")
    public List<Patient> myCitizens(@RequestParam(required = false) String q) {
        User asha = currentUserService.requireUser();
        if (q != null && !q.isBlank()) {
            return patientRepository.findByPatientNameContainingIgnoreCase(q).stream()
                    .filter(p -> patientAccessService.canAccess(asha, p))
                    .toList();
        }
        return patientAccessService.visiblePatients(asha);
    }

    @GetMapping("/dashboard")
    public Map<String, Object> dashboard() {
        return dashboardService.ashaDashboard(currentUserService.requireUser());
    }
}
