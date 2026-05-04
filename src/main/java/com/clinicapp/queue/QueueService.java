package com.clinicapp.queue;

import com.clinicapp.clinic.Clinic;
import com.clinicapp.clinic.ClinicRepository;
import com.clinicapp.common.TenantValidator;
import com.clinicapp.common.exception.ResourceNotFoundException;
import com.clinicapp.common.exception.ValidationException;
import com.clinicapp.patient.Patient;
import com.clinicapp.patient.PatientRepository;
import com.clinicapp.queue.dto.*;
import com.clinicapp.user.AppUser;
import com.clinicapp.visit.Visit;
import com.clinicapp.visit.VisitRepository;
import com.clinicapp.visit.VisitStatus;
import com.clinicapp.visit.VisitType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
public class QueueService {

    private final WalkinRepository walkinRepository;
    private final PatientRepository patientRepository;
    private final ClinicRepository clinicRepository;
    private final VisitRepository visitRepository;
    private final TenantValidator tenantValidator;

    public QueueService(WalkinRepository walkinRepository,
                        PatientRepository patientRepository,
                        ClinicRepository clinicRepository,
                        VisitRepository visitRepository,
                        TenantValidator tenantValidator) {
        this.walkinRepository = walkinRepository;
        this.patientRepository = patientRepository;
        this.clinicRepository = clinicRepository;
        this.visitRepository = visitRepository;
        this.tenantValidator = tenantValidator;
    }

    @Transactional
    public WalkinResponse registerWalkin(UUID clinicId, CreateWalkinRequest request, AppUser user) {
        tenantValidator.validate(clinicId, user);
        Clinic clinic = clinicRepository.findById(clinicId)
                .orElseThrow(() -> new ResourceNotFoundException("Clinic not found"));

        Patient patient = null;
        if (request.patientPhone() != null && !request.patientPhone().isBlank()) {
            patient = resolveOrCreatePatient(clinic, request.patientName(), request.patientPhone());
        }

        int nextToken = walkinRepository.findMaxTokenNumber(clinicId, LocalDate.now())
                .map(max -> max + 1).orElse(1);

        Walkin walkin = new Walkin();
        walkin.setId(UUID.randomUUID());
        walkin.setClinic(clinic);
        walkin.setPatient(patient);
        walkin.setTokenNumber(nextToken);
        walkin.setQueueDate(LocalDate.now());
        walkin.setStatus(WalkinStatus.WAITING);
        walkinRepository.save(walkin);

        // Create visit immediately on walkin registration
        Visit visit = new Visit();
        visit.setId(UUID.randomUUID());
        visit.setClinic(clinic);
        visit.setPatient(patient);
        visit.setVisitType(VisitType.WALKIN);
        visit.setReferenceId(walkin.getId());
        visit.setVisitDate(LocalDate.now());
        visit.setStatus(VisitStatus.COMPLETED);
        visitRepository.save(visit);

        if (patient != null) {
            patient.setLastVisitDate(LocalDate.now());
            patientRepository.save(patient);
        }

        String patientName = patient != null ? patient.getName() : request.patientName();
        return new WalkinResponse(walkin.getId(), walkin.getTokenNumber(),
                patientName, walkin.getQueueDate(), walkin.getStatus().name());
    }

    public QueueResponse getQueue(UUID clinicId, AppUser user) {
        tenantValidator.validate(clinicId, user);
        List<Walkin> all = walkinRepository.findByClinicIdAndQueueDateOrderByTokenNumberAsc(clinicId, LocalDate.now());

        long waiting = all.stream().filter(w -> w.getStatus() == WalkinStatus.WAITING).count();
        long seen = all.stream().filter(w -> w.getStatus() == WalkinStatus.SEEN).count();
        long left = all.stream().filter(w -> w.getStatus() == WalkinStatus.LEFT).count();

        int currentToken = all.stream()
                .filter(w -> w.getStatus() == WalkinStatus.SEEN)
                .mapToInt(Walkin::getTokenNumber)
                .max().orElse(0);

        List<WalkinResponse> queueItems = all.stream().map(this::toResponse).toList();

        return new QueueResponse(LocalDate.now(), currentToken, waiting, seen, left, queueItems);
    }

    @Transactional
    public QueueResponse advanceQueue(UUID clinicId, AppUser user) {
        tenantValidator.validate(clinicId, user);
        List<Walkin> waiting = walkinRepository.findWaitingByClinicAndDate(clinicId, LocalDate.now());
        if (waiting.isEmpty()) {
            return getQueue(clinicId, user);
        }
        Walkin next = waiting.get(0);
        next.setStatus(WalkinStatus.SEEN);
        walkinRepository.save(next);
        return getQueue(clinicId, user);
    }

    @Transactional
    public WalkinResponse updateWalkinStatus(UUID clinicId, UUID walkinId,
                                             UpdateWalkinStatusRequest request, AppUser user) {
        tenantValidator.validate(clinicId, user);
        Walkin walkin = walkinRepository.findById(walkinId)
                .filter(w -> w.getClinic().getId().equals(clinicId))
                .orElseThrow(() -> new ResourceNotFoundException("Walk-in not found"));

        WalkinStatus newStatus;
        try {
            newStatus = WalkinStatus.valueOf(request.status());
        } catch (IllegalArgumentException e) {
            throw new ValidationException("Invalid status: " + request.status());
        }

        walkin.setStatus(newStatus);
        walkinRepository.save(walkin);

        if (newStatus == WalkinStatus.LEFT) {
            visitRepository.findByReferenceId(walkin.getId()).ifPresent(visit -> {
                visit.setStatus(VisitStatus.LEFT);
                visitRepository.save(visit);
            });
        }

        String patientName = walkin.getPatient() != null ? walkin.getPatient().getName() : "Unknown";
        return new WalkinResponse(walkin.getId(), walkin.getTokenNumber(),
                patientName, walkin.getQueueDate(), walkin.getStatus().name());
    }

    private Patient resolveOrCreatePatient(Clinic clinic, String name, String phone) {
        return patientRepository.findByClinicIdAndPhone(clinic.getId(), phone)
                .orElseGet(() -> {
                    Patient p = new Patient();
                    p.setId(UUID.randomUUID());
                    p.setClinic(clinic);
                    p.setName(name);
                    p.setPhone(phone);
                    p.setFirstVisitDate(LocalDate.now());
                    p.setLastVisitDate(LocalDate.now());
                    return patientRepository.save(p);
                });
    }

    private WalkinResponse toResponse(Walkin w) {
        String name = w.getPatient() != null ? w.getPatient().getName() : "Anonymous";
        return new WalkinResponse(w.getId(), w.getTokenNumber(), name, w.getQueueDate(), w.getStatus().name());
    }
}