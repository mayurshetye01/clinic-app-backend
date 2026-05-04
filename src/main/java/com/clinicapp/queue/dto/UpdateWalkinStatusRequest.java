package com.clinicapp.queue.dto;

import jakarta.validation.constraints.NotNull;

public record UpdateWalkinStatusRequest(
        @NotNull String status
) {}