package com.clinicapp.patient;

import com.clinicapp.common.TenantValidator;
import com.clinicapp.common.exception.ResourceNotFoundException;
import com.clinicapp.patient.dto.PatientDetailResponse;
import com.clinicapp.patient.dto.PatientResponse;
import com.clinicapp.user.AppUser;
import com.clinicapp.visit.Visit;
import com.clinicapp.visit.VisitRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class PatientService {

    private final PatientRepository patientRepository;
    private final VisitRepository visitRepository;
    private final TenantValidator tenantValidator;

    public PatientService(PatientRepository patientRepository,
                          VisitRepository visitRepository,
                          TenantValidator tenantValidator) {
        this.patientRepository = patientRepository;
        this.visitRepository = visitRepository;
        this.tenantValidator = tenantValidator;
    }

    public List<PatientResponse> searchPatients(UUID clinicId, String search, AppUser user) {
        tenantValidator.validate(clinicId, user);
        return patientRepository.searchByClinicIdAndNameOrPhone(clinicId, search)
                .stream()
                .map(p -> new PatientResponse(
                        p.getId(), p.getName(), p.getPhone(),
                        p.getFirstVisitDate(), p.getLastVisitDate()))
                .toList();
    }

    public PatientDetailResponse getPatientDetail(UUID clinicId, UUID patientId, AppUser user) {
        tenantValidator.validate(clinicId, user);
        Patient patient = patientRepository.findById(patientId)
                .filter(p -> p.getClinic().getId().equals(clinicId))
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found"));

        List<Visit> visits = visitRepository.findByClinicIdAndPatientIdOrderByVisitDateDesc(clinicId, patientId);
        List<PatientDetailResponse.VisitSummary> visitSummaries = visits.stream()
                .map(v -> new PatientDetailResponse.VisitSummary(
                        v.getId(), v.getVisitDate(),
                        v.getVisitType().name(), v.getStatus().name()))
                .toList();

        return new PatientDetailResponse(
                patient.getId(), patient.getName(), patient.getPhone(),
                patient.getFirstVisitDate(), patient.getLastVisitDate(),
                visitSummaries);
    }
}