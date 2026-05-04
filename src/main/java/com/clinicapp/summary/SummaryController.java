package com.clinicapp.summary;

import com.clinicapp.user.AppUser;
import com.clinicapp.user.AppUserRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/clinics/{clinicId}/summaries")
public class SummaryController {

    private final SummaryService summaryService;
    private final AppUserRepository appUserRepository;

    public SummaryController(SummaryService summaryService, AppUserRepository appUserRepository) {
        this.summaryService = summaryService;
        this.appUserRepository = appUserRepository;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('DOCTOR', 'SUPER_ADMIN')")
    public ResponseEntity<List<MonthlySummary>> getSummaries(
            @PathVariable UUID clinicId,
            Authentication authentication) {
        AppUser user = appUserRepository.findByUsername(authentication.getName()).orElseThrow();
        return ResponseEntity.ok(summaryService.getSummaries(clinicId, user));
    }

    @GetMapping("/{year}/{month}")
    @PreAuthorize("hasAnyRole('DOCTOR', 'SUPER_ADMIN')")
    public ResponseEntity<MonthlySummary> getSummary(
            @PathVariable UUID clinicId,
            @PathVariable int year,
            @PathVariable int month,
            Authentication authentication) {
        AppUser user = appUserRepository.findByUsername(authentication.getName()).orElseThrow();
        return ResponseEntity.ok(summaryService.getSummary(clinicId, year, month, user));
    }
}