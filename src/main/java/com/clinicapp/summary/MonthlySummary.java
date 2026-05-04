package com.clinicapp.summary;

import com.clinicapp.clinic.Clinic;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "monthly_summary")
@Getter
@Setter
public class MonthlySummary {

    @Id
    @Column(name = "id")
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "clinic_id", nullable = false)
    private Clinic clinic;

    @Column(name = "month", nullable = false)
    private int month;

    @Column(name = "year", nullable = false)
    private int year;

    @Column(name = "total_patients", nullable = false)
    private int totalPatients;

    @Column(name = "appointment_noshows", nullable = false)
    private int appointmentNoshows;

    @Column(name = "busiest_day")
    private String busiestDay;

    @Column(name = "new_patients", nullable = false)
    private int newPatients;

    @Column(name = "returning_patients", nullable = false)
    private int returningPatients;

    @Column(name = "whatsapp_sent", nullable = false)
    private boolean whatsappSent = false;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
}