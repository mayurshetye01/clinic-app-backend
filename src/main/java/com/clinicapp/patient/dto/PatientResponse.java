package com.clinicapp.patient.dto;

import java.time.LocalDate;
import java.util.UUID;

public record PatientResponse(
        UUID patientId,
        String name,
        String phone,
        LocalDate firstVisitDate,
        LocalDate lastVisitDate
) {}