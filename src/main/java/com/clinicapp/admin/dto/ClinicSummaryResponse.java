package com.clinicapp.admin.dto;

import java.time.LocalDateTime;
import java.util.UUID;

public record ClinicSummaryResponse(
        UUID clinicId,
        String name,
        String doctorName,
        String town,
        String phone,
        boolean active,
        LocalDateTime createdAt
) {}