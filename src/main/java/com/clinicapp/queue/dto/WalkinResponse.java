package com.clinicapp.queue.dto;

import java.time.LocalDate;
import java.util.UUID;

public record WalkinResponse(
        UUID walkinId,
        int tokenNumber,
        String patientName,
        LocalDate queueDate,
        String status
) {}