package com.innovation.lombokprg.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.innovation.lombokprg.model.Hospital;
import com.innovation.lombokprg.model.HospitalResource;
import com.innovation.lombokprg.repository.HospitalRepository;
import com.innovation.lombokprg.repository.HospitalResourceRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

@Service
@ConditionalOnProperty(
    name = "synthetic.data.enabled",
    havingValue = "true",
    matchIfMissing = false
)
public class SyntheticDataScheduler {

    private final HospitalRepository hospitalRepository;
    private final HospitalResourceRepository resourceRepository;

    public SyntheticDataScheduler(
            HospitalRepository hospitalRepository,
            HospitalResourceRepository resourceRepository
    ) {
        this.hospitalRepository = hospitalRepository;
        this.resourceRepository = resourceRepository;
    }

    /**
     * Runs automatically every 30 seconds.
     *
     * This generates changing synthetic operational data
     * for all hospitals available in the database.
     */
    @Scheduled(
            fixedRateString = "${synthetic.data.interval-ms:30000}"
    )
    @Transactional
    public void generateSyntheticOperationalData() {

        List<Hospital> hospitals =
                hospitalRepository.findAll();

        if (hospitals.isEmpty()) {
            System.out.println(
                    "[Arogya Disha] No hospitals found. "
                    + "Synthetic data generation skipped."
            );
            return;
        }

        for (Hospital hospital : hospitals) {

            try {
                Optional<HospitalResource> existingResource =
                        resourceRepository.findByHospital(hospital);

                HospitalResource resource =
                        existingResource.orElseGet(
                                HospitalResource::new
                        );

                resource.setHospital(hospital);

                /*
                 * Existing hospital resource information
                 */
                generateBasicResources(resource);

                /*
                 * Seven Arogya Disha operational factors
                 */
                resource.setPatientDemand(
                        randomValue(35, 95)
                );

                resource.setStaffWorkload(
                        randomValue(25, 90)
                );

                resource.setMedicineStock(
                        randomValue(30, 100)
                );

                resource.setDiagnosticAvailability(
                        randomValue(35, 100)
                );

                resource.setEquipmentAvailability(
                        randomValue(35, 100)
                );

                resource.setEquipmentDowntime(
                        randomValue(0, 65)
                );

                resource.setServiceCapacity(
                        randomValue(30, 95)
                );

                resource.setOperationalNotes(
                        "Synthetic operational data generated "
                        + "for Arogya Disha research demonstration."
                );

                resource.setLastUpdated(
                        LocalDateTime.now()
                );

                resourceRepository.save(resource);

                System.out.println(
                        "[Arogya Disha] Updated synthetic data for hospital: "
                        + hospital.getId()
                );

            } catch (Exception exception) {

                System.err.println(
                        "[Arogya Disha] Failed to update hospital "
                        + hospital.getId()
                        + ": "
                        + exception.getMessage()
                );
            }
        }

        System.out.println(
                "[Arogya Disha] Synthetic data generation completed."
        );
    }

    /**
     * Generates basic hospital resource values.
     */
    private void generateBasicResources(
            HospitalResource resource
    ) {

        int totalBeds = randomValue(50, 250);

        int availableBeds = randomValue(
                5,
                Math.max(5, totalBeds - 5)
        );

        int totalIcuBeds = randomValue(5, 40);

        int availableIcuBeds = randomValue(
                1,
                Math.max(1, totalIcuBeds - 1)
        );

        resource.setTotalBeds(totalBeds);
        resource.setAvailableBeds(availableBeds);

        resource.setTotalICUBeds(totalIcuBeds);
        resource.setAvailableICUBeds(availableIcuBeds);

        resource.setOxygenCylinders(
                randomValue(10, 100)
        );

        resource.setAmbulances(
                randomValue(1, 15)
        );

        resource.setBloodUnits(
                randomValue(5, 80)
        );

        resource.setAvailableDoctors(
                randomValue(2, 30)
        );
    }

    /**
     * Returns a random integer between min and max,
     * including both values.
     */
    private int randomValue(
            int min,
            int max
    ) {
        return ThreadLocalRandom.current()
                .nextInt(min, max + 1);
    }
}