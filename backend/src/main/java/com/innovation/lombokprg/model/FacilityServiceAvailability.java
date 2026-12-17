package com.innovation.lombokprg.model;

import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

@Data
@Entity
@Table(
    name = "facility_service_availability",
    uniqueConstraints = @UniqueConstraint(
        name = "uk_facility_service_code",
        columnNames = {"hospital_id", "service_code"}
    )
)
public class FacilityServiceAvailability {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // One service record belongs to one registered hospital.
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "hospital_id", nullable = false)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private Hospital hospital;

    @Column(name = "service_code", nullable = false, length = 50)
    @NotBlank
    private String serviceCode;

    @Column(nullable = false, length = 120)
    @NotBlank
    private String serviceName;

    // AVAILABLE, LIMITED, UNAVAILABLE or UNKNOWN.
    @Column(nullable = false, length = 20)
    @NotBlank
    private String availabilityStatus = "UNKNOWN";

    // Staffing for this particular service.
    @Min(0)
    private Integer totalDoctors;

    @Min(0)
    private Integer availableDoctors;

    // Current service workload.
    @Min(0)
    private Integer patientsWaiting;

    @Min(0)
    private Integer estimatedWaitMinutes;

    @Min(0)
    private Integer availableAppointmentSlots;

    // Optional operational features used by the bottleneck model.
    @Min(0)
    @Max(100)
    private Integer patientDemandIndex;

    @Min(0)
    @Max(100)
    private Integer staffWorkloadPercent;

    @Min(0)
    @Max(100)
    private Integer medicineStockPercent;

    @Min(0)
    @Max(100)
    private Integer diagnosticAvailabilityPercent;

    @Min(0)
    @Max(100)
    private Integer equipmentAvailabilityPercent;

    @DecimalMin("0.0")
    @DecimalMax("72.0")
    private Double equipmentDowntimeHours;

    @Min(0)
    @Max(100)
    private Integer serviceCapacityPercent;

    @Column(length = 1000)
    private String operationalNotes;

    // Set by the backend, not supplied by the browser.
    @Column(nullable = false, length = 50)
    private String dataSource = "FACILITY_STAFF_MANUAL";

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "updated_by_user_id")
    @JsonIgnore
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private User updatedBy;

    private LocalDateTime lastUpdated;

    @PrePersist
    protected void onCreate() {
        lastUpdated = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        lastUpdated = LocalDateTime.now();
    }
}