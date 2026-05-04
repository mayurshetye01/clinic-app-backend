package com.clinicapp.appointment.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.time.LocalTime;

public record CreateAppointmentRequest(
        @NotBlank String patientName,
        @NotBlank String patientPhone,
        @NotNull LocalDate scheduledDate,
        @NotNull LocalTime scheduledTime
) {}