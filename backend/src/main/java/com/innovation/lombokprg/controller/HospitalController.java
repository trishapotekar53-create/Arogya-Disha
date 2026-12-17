package com.innovation.lombokprg.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.innovation.lombokprg.model.Hospital;
import com.innovation.lombokprg.service.HospitalService;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "http://localhost:3000")
public class HospitalController {

    @Autowired
    private HospitalService hospitalService;

    @PostMapping("/hospitals")
    public ResponseEntity<Hospital> addHospital(@RequestBody Hospital hospital) {

        Hospital savedHospital = hospitalService.insert(hospital);

        return new ResponseEntity<>(savedHospital, HttpStatus.CREATED);
    }

    @GetMapping("/hospitals")
    public ResponseEntity<List<Hospital>> getAllHospitals() {

        List<Hospital> hospitals = hospitalService.getAll();

        return new ResponseEntity<>(hospitals, HttpStatus.OK);
    }

    @GetMapping("/hospitals/{id}")
    public ResponseEntity<Hospital> getHospital(@PathVariable Long id) {

        Hospital hospital = hospitalService.search(id);

        if (hospital == null) {
            return new ResponseEntity<>(HttpStatus.NOT_FOUND);
        }

        return new ResponseEntity<>(hospital, HttpStatus.OK);
    }

    @PutMapping("/hospitals/{id}")
    public ResponseEntity<Hospital> updateHospital(
            @PathVariable Long id,
            @RequestBody Hospital hospital) {

        hospital.setId(id);

        Hospital updatedHospital = hospitalService.update(hospital);

        if (updatedHospital == null) {
            return new ResponseEntity<>(HttpStatus.NOT_FOUND);
        }

        return new ResponseEntity<>(updatedHospital, HttpStatus.OK);
    }

    @DeleteMapping("/hospitals/{id}")
    public ResponseEntity<Void> deleteHospital(@PathVariable Long id) {

        hospitalService.delete(id);

        return new ResponseEntity<>(HttpStatus.NO_CONTENT);
    }
}