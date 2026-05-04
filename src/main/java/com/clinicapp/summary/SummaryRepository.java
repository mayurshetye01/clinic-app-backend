package com.clinicapp.summary;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SummaryRepository extends JpaRepository<MonthlySummary, UUID> {
    List<MonthlySummary> findByClinicIdOrderByYearDescMonthDesc(UUID clinicId);
    Optional<MonthlySummary> findByClinicIdAndYearAndMonth(UUID clinicId, int year, int month);
}