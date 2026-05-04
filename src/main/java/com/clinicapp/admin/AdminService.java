package com.clinicapp.admin;

import com.clinicapp.admin.dto.ClinicSummaryResponse;
import com.clinicapp.admin.dto.CreateClinicRequest;
import com.clinicapp.clinic.Clinic;
import com.clinicapp.clinic.ClinicRepository;
import com.clinicapp.common.exception.ResourceNotFoundException;
import com.clinicapp.user.AppUser;
import com.clinicapp.user.AppUserRepository;
import com.clinicapp.user.Role;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class AdminService {

    private final ClinicRepository clinicRepository;
    private final AppUserRepository appUserRepository;
    private final PasswordEncoder passwordEncoder;

    public AdminService(ClinicRepository clinicRepository,
                        AppUserRepository appUserRepository,
                        PasswordEncoder passwordEncoder) {
        this.clinicRepository = clinicRepository;
        this.appUserRepository = appUserRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public ClinicSummaryResponse createClinic(CreateClinicRequest request) {
        Clinic clinic = new Clinic();
        clinic.setId(UUID.randomUUID());
        clinic.setName(request.name());
        clinic.setDoctorName(request.doctorName());
        clinic.setAddress(request.address());
        clinic.setTown(request.town());
        clinic.setPhone(request.phone());
        clinic.setActive(true);
        clinicRepository.save(clinic);

        AppUser doctor = new AppUser();
        doctor.setId(UUID.randomUUID());
        doctor.setClinic(clinic);
        doctor.setUsername(request.doctorUsername());
        doctor.setPasswordHash(passwordEncoder.encode(request.doctorPassword()));
        doctor.setRole(Role.DOCTOR);
        doctor.setName(request.doctorName());
        doctor.setPhone(request.doctorPhone());
        doctor.setActive(true);
        appUserRepository.save(doctor);

        AppUser receptionist = new AppUser();
        receptionist.setId(UUID.randomUUID());
        receptionist.setClinic(clinic);
        receptionist.setUsername(request.receptionistUsername());
        receptionist.setPasswordHash(passwordEncoder.encode(request.receptionistPassword()));
        receptionist.setRole(Role.RECEPTIONIST);
        receptionist.setName(request.receptionistName());
        receptionist.setPhone(request.receptionistPhone());
        receptionist.setActive(true);
        appUserRepository.save(receptionist);

        return toResponse(clinic);
    }

    public List<ClinicSummaryResponse> listClinics() {
        return clinicRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional
    public ClinicSummaryResponse deactivateClinic(UUID clinicId) {
        Clinic clinic = getClinic(clinicId);
        clinic.setActive(false);
        clinicRepository.save(clinic);
        return toResponse(clinic);
    }

    @Transactional
    public ClinicSummaryResponse activateClinic(UUID clinicId) {
        Clinic clinic = getClinic(clinicId);
        clinic.setActive(true);
        clinicRepository.save(clinic);
        return toResponse(clinic);
    }

    private Clinic getClinic(UUID clinicId) {
        return clinicRepository.findById(clinicId)
                .orElseThrow(() -> new ResourceNotFoundException("Clinic not found"));
    }

    private ClinicSummaryResponse toResponse(Clinic c) {
        return new ClinicSummaryResponse(c.getId(), c.getName(), c.getDoctorName(),
                c.getTown(), c.getPhone(), c.isActive(), c.getCreatedAt());
    }
}