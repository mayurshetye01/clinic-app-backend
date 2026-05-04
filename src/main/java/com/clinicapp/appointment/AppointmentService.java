package com.clinicapp.appointment;

import com.clinicapp.appointment.dto.*;
import com.clinicapp.clinic.Clinic;
import com.clinicapp.clinic.ClinicRepository;
import com.clinicapp.common.TenantValidator;
import com.clinicapp.common.exception.ResourceNotFoundException;
import com.clinicapp.common.exception.ValidationException;
import com.clinicapp.patient.Patient;
import com.clinicapp.patient.PatientRepository;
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
public class AppointmentService {

    private final AppointmentRepository appointmentRepository;
    private final PatientRepository patientRepository;
    private final ClinicRepository clinicRepository;
    private final VisitRepository visitRepository;
    private final TenantValidator tenantValidator;

    public AppointmentService(AppointmentRepository appointmentRepository,
                              PatientRepository patientRepository,
                              ClinicRepository clinicRepository,
                              VisitRepository visitRepository,
                              TenantValidator tenantValidator) {
        this.appointmentRepository = appointmentRepository;
        this.patientRepository = patientRepository;
        this.clinicRepository = clinicRepository;
        this.visitRepository = visitRepository;
        this.tenantValidator = tenantValidator;
    }

    @Transactional
    public AppointmentResponse createAppointment(UUID clinicId, CreateAppointmentRequest request, AppUser user) {
        tenantValidator.validate(clinicId, user);
        Clinic clinic = clinicRepository.findById(clinicId)
                .orElseThrow(() -> new ResourceNotFoundException("Clinic not found"));

        Patient patient = resolveOrCreatePatient(clinic, request.patientName(), request.patientPhone());

        Appointment appointment = new Appointment();
        appointment.setId(UUID.randomUUID());
        appointment.setClinic(clinic);
        appointment.setPatient(patient);
        appointment.setScheduledDate(request.scheduledDate());
        appointment.setScheduledTime(request.scheduledTime());
        appointment.setStatus(AppointmentStatus.SCHEDULED);
        appointmentRepository.save(appointment);

        return toResponse(appointment);
    }

    public List<AppointmentResponse> getAppointments(UUID clinicId, LocalDate date, AppUser user) {
        tenantValidator.validate(clinicId, user);
        return appointmentRepository
                .findByClinicIdAndScheduledDateOrderByScheduledTimeAsc(clinicId, date)
                .stream().map(this::toResponse).toList();
    }

    @Transactional
    public AppointmentResponse updateStatus(UUID clinicId, UUID appointmentId,
                                            UpdateAppointmentStatusRequest request, AppUser user) {
        tenantValidator.validate(clinicId, user);
        Appointment appointment = getAppointmentForClinic(clinicId, appointmentId);

        AppointmentStatus newStatus;
        try {
            newStatus = AppointmentStatus.valueOf(request.status());
        } catch (IllegalArgumentException e) {
            throw new ValidationException("Invalid status: " + request.status());
        }

        appointment.setStatus(newStatus);
        appointmentRepository.save(appointment);

        if (newStatus == AppointmentStatus.SHOWED_UP) {
            createVisit(appointment, VisitStatus.COMPLETED);
            updatePatientLastVisit(appointment.getPatient());
        } else if (newStatus == AppointmentStatus.CANCELLED) {
            createVisit(appointment, VisitStatus.CANCELLED);
        }

        return toResponse(appointment);
    }

    @Transactional
    public AppointmentResponse reschedule(UUID clinicId, UUID appointmentId,
                                          RescheduleAppointmentRequest request, AppUser user) {
        tenantValidator.validate(clinicId, user);
        Appointment original = getAppointmentForClinic(clinicId, appointmentId);

        Appointment newAppointment = new Appointment();
        newAppointment.setId(UUID.randomUUID());
        newAppointment.setClinic(original.getClinic());
        newAppointment.setPatient(original.getPatient());
        newAppointment.setScheduledDate(request.newDate());
        newAppointment.setScheduledTime(request.newTime());
        newAppointment.setStatus(AppointmentStatus.SCHEDULED);
        appointmentRepository.save(newAppointment);

        original.setStatus(AppointmentStatus.RESCHEDULED);
        original.setRescheduledTo(newAppointment.getId());
        appointmentRepository.save(original);

        return toResponse(newAppointment);
    }

    @Transactional
    public void cancelAppointment(UUID clinicId, UUID appointmentId, AppUser user) {
        tenantValidator.validate(clinicId, user);
        Appointment appointment = getAppointmentForClinic(clinicId, appointmentId);
        appointment.setStatus(AppointmentStatus.CANCELLED);
        appointmentRepository.save(appointment);
        createVisit(appointment, VisitStatus.CANCELLED);
    }

    private Appointment getAppointmentForClinic(UUID clinicId, UUID appointmentId) {
        return appointmentRepository.findById(appointmentId)
                .filter(a -> a.getClinic().getId().equals(clinicId))
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found"));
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

    private void createVisit(Appointment appointment, VisitStatus status) {
        Visit visit = new Visit();
        visit.setId(UUID.randomUUID());
        visit.setClinic(appointment.getClinic());
        visit.setPatient(appointment.getPatient());
        visit.setVisitType(VisitType.APPOINTMENT);
        visit.setReferenceId(appointment.getId());
        visit.setVisitDate(appointment.getScheduledDate());
        visit.setStatus(status);
        visitRepository.save(visit);
    }

    private void updatePatientLastVisit(Patient patient) {
        patient.setLastVisitDate(LocalDate.now());
        patientRepository.save(patient);
    }

    private AppointmentResponse toResponse(Appointment a) {
        return new AppointmentResponse(
                a.getId(),
                a.getPatient().getId(),
                a.getPatient().getName(),
                a.getPatient().getPhone(),
                a.getScheduledDate(),
                a.getScheduledTime(),
                a.getStatus().name(),
                a.isReminderSent()
        );
    }
}