package com.example.demo.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateGroupMemberRequest {

    @NotNull(message = "Salary basic is required")
    @Min(value = 0, message = "Salary must be positive")
    private BigDecimal salaryBasic;

    private BigDecimal allowance;

    private Long roleId;

    private Long positionId;

    private Boolean isGroupAdmin;

    private Boolean isDailySalary;
}
