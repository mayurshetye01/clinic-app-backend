package com.clinicapp.patient;

import com.clinicapp.patient.dto.PatientDetailResponse;
import com.clinicapp.patient.dto.PatientResponse;
import com.clinicapp.user.AppUser;
import com.clinicapp.user.AppUserRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/clinics/{clinicId}/patients")
public class PatientController {

    private final PatientService patientService;
    private final AppUserRepository appUserRepository;

    public PatientController(PatientService patientService, AppUserRepository appUserRepository) {
        this.patientService = patientService;
        this.appUserRepository = appUserRepository;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('DOCTOR', 'RECEPTIONIST')")
    public ResponseEntity<List<PatientResponse>> searchPatients(
            @PathVariable UUID clinicId,
            @RequestParam(defaultValue = "") String search,
            Authentication authentication) {
        AppUser user = appUserRepository.findByUsername(authentication.getName()).orElseThrow();
        return ResponseEntity.ok(patientService.searchPatients(clinicId, search, user));
    }

    @GetMapping("/{patientId}")
    @PreAuthorize("hasAnyRole('DOCTOR', 'RECEPTIONIST')")
    public ResponseEntity<PatientDetailResponse> getPatient(
            @PathVariable UUID clinicId,
            @PathVariable UUID patientId,
            Authentication authentication) {
        AppUser user = appUserRepository.findByUsername(authentication.getName()).orElseThrow();
        return ResponseEntity.ok(patientService.getPatientDetail(clinicId, patientId, user));
    }
}