package com.clinicapp.scheduler;

import com.clinicapp.appointment.Appointment;
import com.clinicapp.appointment.AppointmentRepository;
import com.clinicapp.queue.Walkin;
import com.clinicapp.queue.WalkinRepository;
import com.clinicapp.queue.WalkinStatus;
import com.clinicapp.summary.SummaryService;
import com.clinicapp.visit.Visit;
import com.clinicapp.visit.VisitRepository;
import com.clinicapp.visit.VisitStatus;
import com.clinicapp.visit.VisitType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Component
public class ClinicScheduler {

    private static final Logger log = LoggerFactory.getLogger(ClinicScheduler.class);

    private final AppointmentRepository appointmentRepository;
    private final WalkinRepository walkinRepository;
    private final VisitRepository visitRepository;
    private final SummaryService summaryService;

    public ClinicScheduler(AppointmentRepository appointmentRepository,
                           WalkinRepository walkinRepository,
                           VisitRepository visitRepository,
                           SummaryService summaryService) {
        this.appointmentRepository = appointmentRepository;
        this.walkinRepository = walkinRepository;
        this.visitRepository = visitRepository;
        this.summaryService = summaryService;
    }

    @Scheduled(cron = "0 0 19 * * *")
    @Transactional
    public void sendAppointmentReminders() {
        LocalDate tomorrow = LocalDate.now().plusDays(1);
        List<Appointment> appointments = appointmentRepository.findAllPendingReminders(tomorrow);
        for (Appointment appointment : appointments) {
            log.info("[REMINDER] Clinic: {} | Patient: {} | Phone: {} | Date: {} | Time: {}",
                    appointment.getClinic().getName(),
                    appointment.getPatient().getName(),
                    appointment.getPatient().getPhone(),
                    appointment.getScheduledDate(),
                    appointment.getScheduledTime());
            appointment.setReminderSent(true);
            appointmentRepository.save(appointment);
        }
        log.info("Reminder job complete. Processed {} reminders.", appointments.size());
    }

    @Scheduled(cron = "0 30 3 * * *")
    @Transactional
    public void cleanupStaleQueueEntries() {
        LocalDate today = LocalDate.now();
        List<Walkin> stale = walkinRepository.findStaleWaitingEntries(today);
        for (Walkin walkin : stale) {
            walkin.setStatus(WalkinStatus.LEFT);
            walkinRepository.save(walkin);

            boolean visitExists = visitRepository.findByReferenceId(walkin.getId()).isPresent();
            if (!visitExists) {
                Visit visit = new Visit();
                visit.setId(UUID.randomUUID());
                visit.setClinic(walkin.getClinic());
                visit.setPatient(walkin.getPatient());
                visit.setVisitType(VisitType.WALKIN);
                visit.setReferenceId(walkin.getId());
                visit.setVisitDate(walkin.getQueueDate());
                visit.setStatus(VisitStatus.LEFT);
                visitRepository.save(visit);
            } else {
                visitRepository.findByReferenceId(walkin.getId()).ifPresent(v -> {
                    v.setStatus(VisitStatus.LEFT);
                    visitRepository.save(v);
                });
            }
        }
        log.info("Queue cleanup complete. Marked {} stale entries as LEFT.", stale.size());
    }

    @Scheduled(cron = "0 30 3 1 * *")
    public void generateMonthlySummaries() {
        log.info("Starting monthly summary generation...");
        summaryService.generateMonthlySummaries();
        log.info("Monthly summary generation complete.");
    }
}