package com.clinicapp.admin.dto;

import jakarta.validation.constraints.NotBlank;

public record CreateClinicRequest(
        @NotBlank String name,
        @NotBlank String doctorName,
        String address,
        String town,
        String phone,
        @NotBlank String doctorUsername,
        @NotBlank String doctorPassword,
        String doctorPhone,
        @NotBlank String receptionistName,
        @NotBlank String receptionistUsername,
        @NotBlank String receptionistPassword,
        String receptionistPhone
) {}