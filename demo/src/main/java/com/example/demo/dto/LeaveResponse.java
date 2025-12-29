package com.example.demo.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LeaveResponse {

    private Long id;
    private Long accountId;
    private String accountName; // Full name of requester
    private String accountEmail;

    private LocalDate startDate;
    private LocalDate endDate;
    private Integer totalDays;

    private String reason;
    private String type;
    private String status; // PENDING, APPROVED, REJECTED

    private Long approverId;
    private String approverName;
    private String approverNote;

    private LocalDate createdDate;
    private LocalDate approvedDate;
}
