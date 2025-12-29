package com.example.demo.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Entity
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "leave_request")
public class LeaveRequest {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "account_id", nullable = false)
    private Account account;

    @Column(name = "start_date")
    private LocalDate startDate;

    @Column(name = "end_date")
    private LocalDate endDate;

    @Column(name = "total_days")
    private Integer totalDays;

    private String reason;
    private String type; // ANNUAL, SICK, UNPAID, MATERNITY

    @Enumerated(EnumType.STRING)
    private LeaveStatus status; // PENDING, APPROVED, REJECTED

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "approver_id")
    private Account approver;

    @Column(name = "approver_note")
    private String approverNote;

    @Column(name = "created_date")
    private LocalDate createdDate;

    @Column(name = "approved_date")
    private LocalDate approvedDate;

    // Helper methods for DTO mapping
    @Transient
    public Long getAccountId() {
        return account != null ? account.getId() : null;
    }

    @Transient
    public Long getCompanyId() {
        // Leave doesn't have direct company relationship
        // Return null for now
        return null;
    }

    @Transient
    public Long getGroupId() {
        // Leave doesn't have direct group relationship
        // Return null for now
        return null;
    }

    @Transient
    public String getLeaveType() {
        return type;
    }

    public enum LeaveStatus {
        PENDING, APPROVED, REJECTED
    }
}
