package com.clinicapp.visit;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface VisitRepository extends JpaRepository<Visit, UUID> {

    List<Visit> findByClinicIdAndPatientIdOrderByVisitDateDesc(UUID clinicId, UUID patientId);

    Optional<Visit> findByReferenceId(UUID referenceId);

    @Query("SELECT COUNT(v) FROM Visit v WHERE v.clinic.id = :clinicId " +
            "AND v.visitDate >= :start AND v.visitDate <= :end AND v.status = 'COMPLETED'")
    long countCompletedByClinicAndDateRange(@Param("clinicId") UUID clinicId,
                                            @Param("start") LocalDate start,
                                            @Param("end") LocalDate end);

    @Query("SELECT v.visitDate, COUNT(v) FROM Visit v WHERE v.clinic.id = :clinicId " +
            "AND v.visitDate >= :start AND v.visitDate <= :end AND v.status = 'COMPLETED' " +
            "GROUP BY v.visitDate")
    List<Object[]> countCompletedGroupedByDateInRange(@Param("clinicId") UUID clinicId,
                                                      @Param("start") LocalDate start,
                                                      @Param("end") LocalDate end);

    List<Visit> findByClinicIdAndVisitDateBetween(UUID clinicId, LocalDate start, LocalDate end);

    List<Visit> findByReferenceIdAndVisitType(UUID referenceId, VisitType visitType);
}