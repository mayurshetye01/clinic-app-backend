package com.clinicapp.appointment;

import com.clinicapp.appointment.dto.*;
import com.clinicapp.user.AppUser;
import com.clinicapp.user.AppUserRepository;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/clinics/{clinicId}/appointments")
public class AppointmentController {

    private final AppointmentService appointmentService;
    private final AppUserRepository appUserRepository;

    public AppointmentController(AppointmentService appointmentService,
                                 AppUserRepository appUserRepository) {
        this.appointmentService = appointmentService;
        this.appUserRepository = appUserRepository;
    }

    @PostMapping
    @PreAuthorize("hasRole('RECEPTIONIST')")
    public ResponseEntity<AppointmentResponse> create(
            @PathVariable UUID clinicId,
            @Valid @RequestBody CreateAppointmentRequest request,
            Authentication authentication) {
        AppUser user = getUser(authentication);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(appointmentService.createAppointment(clinicId, request, user));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('DOCTOR', 'RECEPTIONIST')")
    public ResponseEntity<List<AppointmentResponse>> getAppointments(
            @PathVariable UUID clinicId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            Authentication authentication) {
        AppUser user = getUser(authentication);
        LocalDate queryDate = date != null ? date : LocalDate.now();
        return ResponseEntity.ok(appointmentService.getAppointments(clinicId, queryDate, user));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('RECEPTIONIST')")
    public ResponseEntity<AppointmentResponse> updateStatus(
            @PathVariable UUID clinicId,
            @PathVariable UUID id,
            @Valid @RequestBody UpdateAppointmentStatusRequest request,
            Authentication authentication) {
        AppUser user = getUser(authentication);
        return ResponseEntity.ok(appointmentService.updateStatus(clinicId, id, request, user));
    }

    @PostMapping("/{id}/reschedule")
    @PreAuthorize("hasRole('RECEPTIONIST')")
    public ResponseEntity<AppointmentResponse> reschedule(
            @PathVariable UUID clinicId,
            @PathVariable UUID id,
            @Valid @RequestBody RescheduleAppointmentRequest request,
            Authentication authentication) {
        AppUser user = getUser(authentication);
        return ResponseEntity.ok(appointmentService.reschedule(clinicId, id, request, user));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('RECEPTIONIST')")
    public ResponseEntity<Void> cancel(
            @PathVariable UUID clinicId,
            @PathVariable UUID id,
            Authentication authentication) {
        AppUser user = getUser(authentication);
        appointmentService.cancelAppointment(clinicId, id, user);
        return ResponseEntity.noContent().build();
    }

    private AppUser getUser(Authentication authentication) {
        return appUserRepository.findByUsername(authentication.getName()).orElseThrow();
    }
}