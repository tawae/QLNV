package com.example.demo.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.time.LocalTime;

@Entity
@Table(name = "work_group")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Group {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Refactored to @ManyToOne for consistency
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "company_id", nullable = false)
    private Company company;

    @Column(name = "group_name", nullable = false)
    private String groupName;

    // Creator tracking
    @Column(name = "created_by")
    private Long createdBy;

    @Column(name = "created_date")
    private LocalDateTime createdDate;

    // Work Configuration (group-specific)
    @Column(name = "work_start_time")
    private LocalTime workStartTime;

    @Column(name = "work_end_time")
    private LocalTime workEndTime;

    @Column(name = "work_days")
    private String workDays; // e.g., "2,3,4,5,6" - different groups have different schedules

    // Payroll Cycle Config (group-specific)
    @Column(name = "pay_cycle_mode")
    private Integer payCycleMode; // 1: 1-End, 2: 10-10, 3: Custom

    @Column(name = "date_start")
    private Integer dateStart;

    @Column(name = "date_end")
    private Integer dateEnd;

    // Helper method for backward compatibility
    @Transient
    public Long getCompanyId() {
        return company != null ? company.getId() : null;
    }
}
