package com.clinicapp.common;

import com.clinicapp.common.exception.UnauthorizedAccessException;
import com.clinicapp.user.AppUser;
import com.clinicapp.user.Role;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class TenantValidator {

    public void validate(UUID clinicId, AppUser user) {
        if (user.getRole() == Role.SUPER_ADMIN) {
            return;
        }
        if (user.getClinic() == null || !user.getClinic().getId().equals(clinicId)) {
            throw new UnauthorizedAccessException("Access denied: clinic mismatch");
        }
    }
}