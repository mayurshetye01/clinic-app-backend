package com.clinicapp.summary;

import com.clinicapp.appointment.AppointmentRepository;
import com.clinicapp.clinic.Clinic;
import com.clinicapp.clinic.ClinicRepository;
import com.clinicapp.common.TenantValidator;
import com.clinicapp.common.exception.ResourceNotFoundException;
import com.clinicapp.patient.PatientRepository;
import com.clinicapp.user.AppUser;
import com.clinicapp.visit.VisitRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.*;

@Service
public class SummaryService {

    private static final Logger log = LoggerFactory.getLogger(SummaryService.class);

    private final SummaryRepository summaryRepository;
    private final ClinicRepository clinicRepository;
    private final VisitRepository visitRepository;
    private final AppointmentRepository appointmentRepository;
    private final PatientRepository patientRepository;
    private final TenantValidator tenantValidator;

    public SummaryService(SummaryRepository summaryRepository,
                          ClinicRepository clinicRepository,
                          VisitRepository visitRepository,
                          AppointmentRepository appointmentRepository,
                          PatientRepository patientRepository,
                          TenantValidator tenantValidator) {
        this.summaryRepository = summaryRepository;
        this.clinicRepository = clinicRepository;
        this.visitRepository = visitRepository;
        this.appointmentRepository = appointmentRepository;
        this.patientRepository = patientRepository;
        this.tenantValidator = tenantValidator;
    }

    public List<MonthlySummary> getSummaries(UUID clinicId, AppUser user) {
        tenantValidator.validate(clinicId, user);
        return summaryRepository.findByClinicIdOrderByYearDescMonthDesc(clinicId);
    }

    public MonthlySummary getSummary(UUID clinicId, int year, int month, AppUser user) {
        tenantValidator.validate(clinicId, user);
        return summaryRepository.findByClinicIdAndYearAndMonth(clinicId, year, month)
                .orElseThrow(() -> new ResourceNotFoundException("Summary not found"));
    }

    @Transactional
    public void generateMonthlySummaries() {
        LocalDate today = LocalDate.now();
        LocalDate firstOfLastMonth = today.minusMonths(1).withDayOfMonth(1);
        YearMonth lastMonth = YearMonth.of(firstOfLastMonth.getYear(), firstOfLastMonth.getMonth());
        LocalDate start = lastMonth.atDay(1);
        LocalDate end = lastMonth.atEndOfMonth();
        int month = lastMonth.getMonthValue();
        int year = lastMonth.getYear();

        List<Clinic> clinics = clinicRepository.findAll();
        for (Clinic clinic : clinics) {
            if (summaryRepository.findByClinicIdAndYearAndMonth(clinic.getId(), year, month).isPresent()) {
                continue;
            }

            long totalPatients = visitRepository.countCompletedByClinicAndDateRange(clinic.getId(), start, end);
            long noShows = appointmentRepository.countNoShowsByClinicAndDateRange(clinic.getId(), start, end);

            // Busiest day calculation
            List<Object[]> dailyCounts = visitRepository.countCompletedGroupedByDateInRange(clinic.getId(), start, end);
            String busiestDay = null;
            long maxCount = 0;
            Map<DayOfWeek, Long> dayTotals = new EnumMap<>(DayOfWeek.class);
            for (Object[] row : dailyCounts) {
                LocalDate date = (LocalDate) row[0];
                long count = (Long) row[1];
                dayTotals.merge(date.getDayOfWeek(), count, Long::sum);
            }
            for (Map.Entry<DayOfWeek, Long> entry : dayTotals.entrySet()) {
                if (entry.getValue() > maxCount) {
                    maxCount = entry.getValue();
                    busiestDay = entry.getKey().name();
                }
            }

            // New vs returning patients
            long newPatients = patientRepository.countByClinicIdAndFirstVisitDateBetween(
                    clinic.getId(), start, end);
            long returningPatients = Math.max(0, totalPatients - newPatients);

            MonthlySummary summary = new MonthlySummary();
            summary.setId(UUID.randomUUID());
            summary.setClinic(clinic);
            summary.setMonth(month);
            summary.setYear(year);
            summary.setTotalPatients((int) totalPatients);
            summary.setAppointmentNoshows((int) noShows);
            summary.setBusiestDay(busiestDay);
            summary.setNewPatients((int) newPatients);
            summary.setReturningPatients((int) returningPatients);
            summary.setWhatsappSent(false);
            summaryRepository.save(summary);

            log.info("Monthly summary generated for clinic {} ({}/{}): total={}, noShows={}, new={}, returning={}",
                    clinic.getName(), month, year, totalPatients, noShows, newPatients, returningPatients);
        }
    }
}