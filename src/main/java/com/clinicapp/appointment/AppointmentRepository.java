package com.clinicapp.appointment;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface AppointmentRepository extends JpaRepository<Appointment, UUID> {

    List<Appointment> findByClinicIdAndScheduledDateOrderByScheduledTimeAsc(UUID clinicId, LocalDate date);

    @Query("SELECT a FROM Appointment a WHERE a.clinic.id = :clinicId " +
            "AND a.scheduledDate = :tomorrow AND a.status = 'SCHEDULED' AND a.reminderSent = false")
    List<Appointment> findPendingReminders(@Param("clinicId") UUID clinicId,
                                           @Param("tomorrow") LocalDate tomorrow);

    @Query("SELECT a FROM Appointment a WHERE a.scheduledDate = :tomorrow " +
            "AND a.status = 'SCHEDULED' AND a.reminderSent = false")
    List<Appointment> findAllPendingReminders(@Param("tomorrow") LocalDate tomorrow);

    @Query("SELECT COUNT(a) FROM Appointment a WHERE a.clinic.id = :clinicId " +
            "AND a.scheduledDate >= :start AND a.scheduledDate <= :end AND a.status = 'SCHEDULED'")
    long countNoShowsByClinicAndDateRange(@Param("clinicId") UUID clinicId,
                                          @Param("start") LocalDate start,
                                          @Param("end") LocalDate end);
}