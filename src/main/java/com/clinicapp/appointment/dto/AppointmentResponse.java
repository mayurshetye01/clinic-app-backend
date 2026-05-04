package com.clinicapp.appointment.dto;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

public record AppointmentResponse(
        UUID appointmentId,
        UUID patientId,
        String patientName,
        String patientPhone,
        LocalDate scheduledDate,
        LocalTime scheduledTime,
        String status,
        boolean reminderSent
) {}