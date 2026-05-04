package com.clinicapp.patient.dto;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record PatientDetailResponse(
        UUID patientId,
        String name,
        String phone,
        LocalDate firstVisitDate,
        LocalDate lastVisitDate,
        List<VisitSummary> visits
) {
    public record VisitSummary(
            UUID visitId,
            LocalDate visitDate,
            String visitType,
            String status
    ) {}
}