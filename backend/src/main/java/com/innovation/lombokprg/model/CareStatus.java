package com.innovation.lombokprg.model;

public final class CareStatus {

    private CareStatus() {
    }

    public static final String RISK_LOW = "LOW";
    public static final String RISK_MEDIUM = "MEDIUM";
    public static final String RISK_HIGH = "HIGH";
    public static final String RISK_EMERGENCY = "EMERGENCY";

    public static final String APPT_PENDING = "PENDING";
    public static final String APPT_CONFIRMED = "CONFIRMED";
    public static final String APPT_COMPLETED = "COMPLETED";
    public static final String APPT_CANCELLED = "CANCELLED";

    public static final String REF_CREATED = "CREATED";
    public static final String REF_ACCEPTED = "ACCEPTED";
    public static final String REF_APPOINTMENT_BOOKED = "APPOINTMENT_BOOKED";
    public static final String REF_PATIENT_ARRIVED = "PATIENT_ARRIVED";
    public static final String REF_CONSULTATION_COMPLETED = "CONSULTATION_COMPLETED";
    public static final String REF_FOLLOW_UP_REQUIRED = "FOLLOW_UP_REQUIRED";
    public static final String REF_COMPLETED = "COMPLETED";

    public static final String FOLLOW_PENDING = "PENDING";
    public static final String FOLLOW_COMPLETED = "COMPLETED";
    public static final String FOLLOW_MISSED = "MISSED";

    public static String normalizeAppointment(String status) {
        if (status == null || status.isBlank()) {
            return APPT_PENDING;
        }
        String value = status.trim().toUpperCase();
        if ("PENDING".equals(value) || "CONFIRMED".equals(value)
                || "COMPLETED".equals(value) || "CANCELLED".equals(value)) {
            return value;
        }
        return APPT_PENDING;
    }

    public static String normalizeReferral(String status) {
        if (status == null || status.isBlank()) {
            return REF_CREATED;
        }
        return status.trim().toUpperCase().replace(' ', '_');
    }
}
