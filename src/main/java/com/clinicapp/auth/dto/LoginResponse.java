package com.clinicapp.auth.dto;

import java.util.UUID;

public record LoginResponse(
        String token,
        String role,
        String name,
        UUID clinicId,
        String clinicName
) {}