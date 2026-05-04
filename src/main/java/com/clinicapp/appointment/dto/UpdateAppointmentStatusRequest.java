package com.clinicapp.appointment.dto;

import jakarta.validation.constraints.NotNull;

public record UpdateAppointmentStatusRequest(
        @NotNull String status
) {}