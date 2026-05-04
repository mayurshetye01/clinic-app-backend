package com.clinicapp.patient;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PatientRepository extends JpaRepository<Patient, UUID> {

    Optional<Patient> findByClinicIdAndPhone(UUID clinicId, String phone);

    @Query("SELECT p FROM Patient p WHERE p.clinic.id = :clinicId AND " +
            "(LOWER(p.name) LIKE LOWER(CONCAT('%', :search, '%')) OR p.phone LIKE CONCAT('%', :search, '%'))")
    List<Patient> searchByClinicIdAndNameOrPhone(@Param("clinicId") UUID clinicId,
                                                 @Param("search") String search);

    long countByClinicIdAndFirstVisitDateBetween(UUID clinicId, LocalDate start, LocalDate end);
}