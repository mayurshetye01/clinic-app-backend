package com.clinicapp.queue.dto;

import jakarta.validation.constraints.NotBlank;

public record CreateWalkinRequest(
        @NotBlank String patientName,
        String patientPhone
) {}