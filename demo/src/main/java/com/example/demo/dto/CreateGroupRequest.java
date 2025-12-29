package com.example.demo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateGroupRequest {

    @NotNull(message = "Company ID is required")
    private Long companyId;

    @NotBlank(message = "Group name is required")
    private String groupName;

    // Work schedule (optional - can be set later)
    private LocalTime workStartTime;
    private LocalTime workEndTime;
    private String workDays; // e.g., "2,3,4,5,6"

    // Payroll config (optional)
    private Integer payCycleMode;
    private Integer dateStart;
    private Integer dateEnd;
}
