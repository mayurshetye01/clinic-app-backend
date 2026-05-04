package com.clinicapp.admin;

import com.clinicapp.admin.dto.ClinicSummaryResponse;
import com.clinicapp.admin.dto.CreateClinicRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('SUPER_ADMIN')")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @PostMapping("/clinics")
    public ResponseEntity<ClinicSummaryResponse> createClinic(@Valid @RequestBody CreateClinicRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(adminService.createClinic(request));
    }

    @GetMapping("/clinics")
    public ResponseEntity<List<ClinicSummaryResponse>> listClinics() {
        return ResponseEntity.ok(adminService.listClinics());
    }

    @PatchMapping("/clinics/{clinicId}/deactivate")
    public ResponseEntity<ClinicSummaryResponse> deactivate(@PathVariable UUID clinicId) {
        return ResponseEntity.ok(adminService.deactivateClinic(clinicId));
    }

    @PatchMapping("/clinics/{clinicId}/activate")
    public ResponseEntity<ClinicSummaryResponse> activate(@PathVariable UUID clinicId) {
        return ResponseEntity.ok(adminService.activateClinic(clinicId));
    }
}