package com.innovation.lombokprg.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.innovation.lombokprg.model.HospitalResource;
import com.innovation.lombokprg.service.HospitalResourceService;

@RestController
@RequestMapping("/api/resources")
@CrossOrigin(origins = {
        "http://localhost:3000",
        "http://localhost:5173"
})
public class HospitalResourceController {

    @Autowired
    private HospitalResourceService resourceService;

    /*
     * Create operational data for a hospital.
     */
    @PostMapping
    public ResponseEntity<?> insert(
            @RequestBody HospitalResource resource
    ) {
        try {
            HospitalResource savedResource =
                    resourceService.insert(resource);

            return new ResponseEntity<>(
                    savedResource,
                    HttpStatus.CREATED
            );

        } catch (IllegalArgumentException exception) {

            return ResponseEntity
                    .badRequest()
                    .body(exception.getMessage());
        }
    }

    /*
     * Get all hospital operational records.
     */
    @GetMapping
    public ResponseEntity<List<HospitalResource>> getAll() {

        return ResponseEntity.ok(
                resourceService.getAll()
        );
    }

    /*
     * Get one operational record by resource ID.
     */
    @GetMapping("/{id}")
    public ResponseEntity<?> search(
            @PathVariable Long id
    ) {

        HospitalResource resource =
                resourceService.search(id);

        if (resource == null) {
            return ResponseEntity
                    .status(HttpStatus.NOT_FOUND)
                    .body("Operational resource record not found");
        }

        return ResponseEntity.ok(resource);
    }

    /*
     * Update operational data.
     */
    @PutMapping("/{id}")
    public ResponseEntity<?> update(
            @PathVariable Long id,
            @RequestBody HospitalResource resource
    ) {

        try {
            resource.setId(id);

            HospitalResource updatedResource =
                    resourceService.update(resource);

            if (updatedResource == null) {
                return ResponseEntity
                        .status(HttpStatus.NOT_FOUND)
                        .body("Operational resource record not found");
            }

            return ResponseEntity.ok(updatedResource);

        } catch (IllegalArgumentException exception) {

            return ResponseEntity
                    .badRequest()
                    .body(exception.getMessage());
        }
    }

    /*
     * Delete operational data.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(
            @PathVariable Long id
    ) {

        try {
            resourceService.delete(id);

            return ResponseEntity.noContent().build();

        } catch (RuntimeException exception) {

            return ResponseEntity
                    .status(HttpStatus.NOT_FOUND)
                    .body(exception.getMessage());
        }
    }
}