package com.clinicapp.queue.dto;

import java.time.LocalDate;
import java.util.List;

public record QueueResponse(
        LocalDate queueDate,
        int currentToken,
        long totalWaiting,
        long totalSeen,
        long totalLeft,
        List<WalkinResponse> queue
) {}