package com.clinicapp.queue;

import com.clinicapp.queue.dto.*;
import com.clinicapp.user.AppUser;
import com.clinicapp.user.AppUserRepository;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/clinics/{clinicId}/queue")
public class QueueController {

    private final QueueService queueService;
    private final AppUserRepository appUserRepository;

    public QueueController(QueueService queueService, AppUserRepository appUserRepository) {
        this.queueService = queueService;
        this.appUserRepository = appUserRepository;
    }

    @PostMapping
    @PreAuthorize("hasRole('RECEPTIONIST')")
    public ResponseEntity<WalkinResponse> registerWalkin(
            @PathVariable UUID clinicId,
            @Valid @RequestBody CreateWalkinRequest request,
            Authentication authentication) {
        AppUser user = getUser(authentication);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(queueService.registerWalkin(clinicId, request, user));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('DOCTOR', 'RECEPTIONIST')")
    public ResponseEntity<QueueResponse> getQueue(
            @PathVariable UUID clinicId,
            Authentication authentication) {
        AppUser user = getUser(authentication);
        return ResponseEntity.ok(queueService.getQueue(clinicId, user));
    }

    @PatchMapping("/next")
    @PreAuthorize("hasRole('RECEPTIONIST')")
    public ResponseEntity<QueueResponse> advanceQueue(
            @PathVariable UUID clinicId,
            Authentication authentication) {
        AppUser user = getUser(authentication);
        return ResponseEntity.ok(queueService.advanceQueue(clinicId, user));
    }

    @PatchMapping("/{walkinId}/status")
    @PreAuthorize("hasRole('RECEPTIONIST')")
    public ResponseEntity<WalkinResponse> updateStatus(
            @PathVariable UUID clinicId,
            @PathVariable UUID walkinId,
            @Valid @RequestBody UpdateWalkinStatusRequest request,
            Authentication authentication) {
        AppUser user = getUser(authentication);
        return ResponseEntity.ok(queueService.updateWalkinStatus(clinicId, walkinId, request, user));
    }

    private AppUser getUser(Authentication authentication) {
        return appUserRepository.findByUsername(authentication.getName()).orElseThrow();
    }
}