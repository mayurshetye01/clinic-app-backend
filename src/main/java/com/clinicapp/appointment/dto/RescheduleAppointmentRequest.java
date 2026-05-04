package com.clinicapp.appointment.dto;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.time.LocalTime;

public record RescheduleAppointmentRequest(
        @NotNull LocalDate newDate,
        @NotNull LocalTime newTime
) {}