package com.example.demo.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PayrollResponse {
    private Long id;
    private Long accountId;
    private Long groupId;
    private Integer month;
    private Integer year;
    private BigDecimal totalIncome;
    private BigDecimal totalDeduction;
    private BigDecimal bonus;
    private BigDecimal advance;
    private BigDecimal finalSalary;
    private String status; // DRAFT, FINALIZED, PAID
}
