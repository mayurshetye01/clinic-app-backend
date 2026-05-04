package com.clinicapp.queue;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface WalkinRepository extends JpaRepository<Walkin, UUID> {

    List<Walkin> findByClinicIdAndQueueDateOrderByTokenNumberAsc(UUID clinicId, LocalDate date);

    @Query("SELECT MAX(w.tokenNumber) FROM Walkin w WHERE w.clinic.id = :clinicId AND w.queueDate = :date")
    Optional<Integer> findMaxTokenNumber(@Param("clinicId") UUID clinicId, @Param("date") LocalDate date);

    @Query("SELECT w FROM Walkin w WHERE w.clinic.id = :clinicId AND w.queueDate = :date " +
            "AND w.status = 'WAITING' ORDER BY w.tokenNumber ASC")
    List<Walkin> findWaitingByClinicAndDate(@Param("clinicId") UUID clinicId, @Param("date") LocalDate date);

    @Query("SELECT w FROM Walkin w WHERE w.queueDate < :today AND w.status = 'WAITING'")
    List<Walkin> findStaleWaitingEntries(@Param("today") LocalDate today);
}