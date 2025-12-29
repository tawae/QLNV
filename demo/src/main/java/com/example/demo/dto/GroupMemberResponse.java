package com.example.demo.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GroupMemberResponse {

    private Long id;
    private Long groupId;
    private Long accountId;
    private String email;
    private String fullName;
    private Long roleId;
    private Long positionId;
    private BigDecimal salaryBasic;
    private BigDecimal allowance;
    private Boolean isDailySalary;
    private Boolean isGroupAdmin;
}
