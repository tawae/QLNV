package com.example.demo.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.time.LocalTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GroupResponse {
    private Long id;
    private Long companyId;
    private String groupName;
    private Long createdBy;
    private LocalDateTime createdDate;

    // Work configuration
    private LocalTime workStartTime;
    private LocalTime workEndTime;
    private String workDays;

    // Payroll configuration
    private Integer payCycleMode;
    private Integer dateStart;
    private Integer dateEnd;
}
