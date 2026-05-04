package com.clinicapp.auth;

import com.clinicapp.auth.dto.LoginRequest;
import com.clinicapp.auth.dto.LoginResponse;
import com.clinicapp.common.exception.UnauthorizedAccessException;
import com.clinicapp.user.AppUser;
import com.clinicapp.user.AppUserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class AuthService {

    private final AppUserRepository appUserRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    public AuthService(AppUserRepository appUserRepository,
                       PasswordEncoder passwordEncoder,
                       JwtUtil jwtUtil) {
        this.appUserRepository = appUserRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
    }

    public LoginResponse login(LoginRequest request) {
        AppUser user = appUserRepository.findByUsername(request.username())
                .orElseThrow(() -> new UnauthorizedAccessException("Invalid credentials"));

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new UnauthorizedAccessException("Invalid credentials");
        }

        if (!user.isActive()) {
            throw new UnauthorizedAccessException("Account is inactive");
        }

        UUID clinicId = user.getClinic() != null ? user.getClinic().getId() : null;
        String clinicName = user.getClinic() != null ? user.getClinic().getName() : null;

        String token = jwtUtil.generateToken(user.getUsername(), user.getRole().name(), clinicId, user.getName());
        return new LoginResponse(token, user.getRole().name(), user.getName(), clinicId, clinicName);
    }
}