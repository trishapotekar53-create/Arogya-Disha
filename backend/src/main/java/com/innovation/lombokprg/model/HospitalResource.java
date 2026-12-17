package com.innovation.lombokprg.model;

import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

import lombok.Data;

@Data
@Entity
public class HospitalResource {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /*
     * One operational record belongs to one hospital.
     */
    @OneToOne
    @JoinColumn(name = "hospital_id", nullable = false, unique = true)
    @JsonIgnoreProperties({
        "hibernateLazyInitializer",
        "handler"
    })
    private Hospital hospital;

    /*
     * Existing resource fields
     */
    @Min(0)
    private int totalBeds;

    @Min(0)
    private int availableBeds;

    @Min(0)
    private int totalICUBeds;

    @Min(0)
    private int availableICUBeds;

    @Min(0)
    private int oxygenCylinders;

    @Min(0)
    private int ambulances;

    @Min(0)
    private int bloodUnits;

    @Min(0)
    private int availableDoctors;

    /*
     * Arogya Disha operational factors
     *
     * All values are represented on a 0-100 scale.
     */

    /*
     * 0 = no demand
     * 100 = extremely high patient demand
     */
    @Min(0)
    @Max(100)
    private int patientDemand;

    /*
     * 0 = staff have no workload
     * 100 = staff are completely overloaded
     */
    @Min(0)
    @Max(100)
    private int staffWorkload;

    /*
     * 0 = medicines unavailable
     * 100 = medicines fully available
     */
    @Min(0)
    @Max(100)
    private int medicineStock;

    /*
     * 0 = diagnostics unavailable
     * 100 = diagnostics fully available
     */
    @Min(0)
    @Max(100)
    private int diagnosticAvailability;

    /*
     * 0 = equipment unavailable
     * 100 = equipment fully available
     */
    @Min(0)
    @Max(100)
    private int equipmentAvailability;

    /*
     * 0 = no equipment downtime
     * 100 = equipment completely unavailable due to downtime
     */
    @Min(0)
    @Max(100)
    private int equipmentDowntime;

    /*
     * 0 = no service capacity
     * 100 = full service capacity
     */
    @Min(0)
    @Max(100)
    private int serviceCapacity;

    /*
     * Optional operational notes entered by an administrator
     * or authorized facility operator.
     */
    private String operationalNotes;

    /*
     * Timestamp of the latest operational update.
     */
    private LocalDateTime lastUpdated;

    /*
     * Automatically set the timestamp before inserting a record.
     */
    @jakarta.persistence.PrePersist
    protected void onCreate() {
        lastUpdated = LocalDateTime.now();
    }

    /*
     * Automatically update the timestamp before modifying a record.
     */
    @jakarta.persistence.PreUpdate
    protected void onUpdate() {
        lastUpdated = LocalDateTime.now();
    }
}