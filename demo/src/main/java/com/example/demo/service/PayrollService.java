package com.example.demo.service;

import com.example.demo.dto.PayrollResponse;
import com.example.demo.exception.InsufficientPermissionException;
import com.example.demo.exception.ResourceNotFoundException;
import com.example.demo.model.*;
import com.example.demo.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class PayrollService {

    private final GroupRepository groupRepository;
    private final GroupMemberRepository groupMemberRepository;
    private final AttendanceRepository attendanceRepository;
    private final DeductionRuleRepository deductionRuleRepository;
    private final DeductionTierRepository deductionTierRepository;
    private final PayrollRepository payrollRepository;
    private final PermissionService permissionService;
    private final AccountRepository accountRepository;

    @Transactional
    public List<Payroll> calculatePayroll(Long groupId, int month, int year) {
        log.info("Calculating payroll for Group ID: {}, Month: {}/{}", groupId, month, year);

        Group group = groupRepository.findById(groupId)
                .orElseThrow(() -> {
                    log.warn("Payroll calculation failed - Group not found with ID: {}", groupId);
                    return new ResourceNotFoundException("Không tìm thấy group với ID: " + groupId);
                });

        // 1. Determine Date Range
        LocalDate[] range = getPayCycleRange(group, month, year);
        LocalDate startDate = range[0];
        LocalDate endDate = range[1];

        // 2. Get Rules & Tiers
        List<DeductionRule> rules = deductionRuleRepository.findByGroupId(groupId);
        // Optimize: Fetch all tiers or fetch lazily. Since rules are few, iterate.

        // 3. Process each member - load Group entity
        Group groupEntity = groupRepository.findById(groupId)
                .orElseThrow(() -> new IllegalArgumentException("Group not found"));
        List<GroupMember> members = groupMemberRepository.findByGroup(groupEntity);

        for (GroupMember member : members) {
            Long accountId = member.getAccount().getId();

            // Get Attendances in range
            List<Attendance> attendances = attendanceRepository.findByAccountIdAndWorkDateBetween(
                    accountId, startDate, endDate);

            // Calculate Gross Income
            BigDecimal salaryBasic = member.getSalaryBasic() != null ? member.getSalaryBasic() : BigDecimal.ZERO;
            BigDecimal allowance = member.getAllowance() != null ? member.getAllowance() : BigDecimal.ZERO;
            BigDecimal grossIncome;

            if (member.isDailySalary()) {
                // Count worked days (PRESENT or LATE)
                long workedDays = attendances.stream()
                        .filter(a -> "PRESENT".equals(a.getStatus()) || "LATE".equals(a.getStatus()))
                        .count();
                grossIncome = salaryBasic.multiply(BigDecimal.valueOf(workedDays)).add(allowance);
            } else {
                // Monthly salary
                // Logic: Full salary if worked enough?
                // Requirement: "Tạm thời tính full"
                grossIncome = salaryBasic.add(allowance);
            }

            // Calculate Deductions
            BigDecimal totalDeduction = BigDecimal.ZERO;

            for (DeductionRule rule : rules) {
                BigDecimal rulePenalty = BigDecimal.ZERO;
                List<DeductionTier> tiers = deductionTierRepository.findByRuleId(rule.getId());

                if ("LATE".equals(rule.getType())) {
                    // Sum penalty for each late occurrence
                    for (Attendance att : attendances) {
                        if ("LATE".equals(att.getStatus()) && att.getLateMinutes() != null
                                && att.getLateMinutes() > 0) {
                            rulePenalty = rulePenalty.add(getPenaltyAmount(att.getLateMinutes(), tiers));
                        }
                    }
                } else if ("ABSENT".equals(rule.getType())) {
                    // Count ABSENT days
                    long absentCount = attendances.stream().filter(a -> "ABSENT".equals(a.getStatus())).count();
                    rulePenalty = getPenaltyAmount((int) absentCount, tiers);
                }
                totalDeduction = totalDeduction.add(rulePenalty);
            }

            BigDecimal finalSalary = grossIncome.subtract(totalDeduction);

            // Handle Bonus and Advance (Default to 0 for now)
            BigDecimal bonus = BigDecimal.ZERO;
            BigDecimal advance = BigDecimal.ZERO;

            // Formula: Final = Income + Bonus - Deduction - Advance
            finalSalary = finalSalary.add(bonus).subtract(advance);

            // Save Payroll
            Payroll payroll = payrollRepository.findByAccountIdAndGroupIdAndMonthAndYear(
                    accountId, groupId, month, year)
                    .orElse(Payroll.builder()
                            .accountId(accountId)
                            .groupId(groupId)
                            .month(month)
                            .year(year)
                            .status("DRAFT")
                            .build());

            payroll.setTotalIncome(grossIncome);
            payroll.setTotalDeduction(totalDeduction);
            payroll.setBonus(bonus);
            payroll.setAdvance(advance);
            payroll.setFinalSalary(finalSalary);
            payrollRepository.save(payroll);
        }

        log.info("Payroll calculation completed for Group ID: {}, processed {} members", groupId, members.size());
        return payrollRepository.findByGroupIdAndMonthAndYear(groupId, month, year);
    }

    /**
     * Get payroll by group and period with permission check
     */
    public List<PayrollResponse> getPayrollByGroupAndPeriod(
            Long groupId, int month, int year, Long requesterId) {
        log.info("Fetching payroll for group: {}, period: {}/{}, requester: {}",
                groupId, month, year, requesterId);

        // Load group
        Group group = groupRepository.findById(groupId)
                .orElseThrow(() -> new ResourceNotFoundException("Group not found"));

        // Permission check: must be group member or company admin
        boolean isCompanyAdmin = permissionService.isCompanyAdmin(
                requesterId, group.getCompany().getId());

        if (!isCompanyAdmin) {
            // Check if group member
            Account account = accountRepository.findById(requesterId)
                    .orElseThrow(() -> new ResourceNotFoundException("Account not found"));
            boolean isGroupMember = groupMemberRepository.existsByGroupAndAccount(group, account);

            if (!isGroupMember) {
                throw new InsufficientPermissionException("Không có quyền xem bảng lương");
            }
        }

        // Fetch and map to DTOs
        List<Payroll> payrolls = payrollRepository.findByGroupIdAndMonthAndYear(
                groupId, month, year);

        return payrolls.stream()
                .map(this::mapToPayrollResponse)
                .collect(Collectors.toList());
    }

    /**
     * Helper: Map Payroll entity to PayrollResponse DTO
     */
    private PayrollResponse mapToPayrollResponse(Payroll payroll) {
        return PayrollResponse.builder()
                .id(payroll.getId())
                .accountId(payroll.getAccountId())
                .groupId(payroll.getGroupId())
                .month(payroll.getMonth())
                .year(payroll.getYear())
                .totalIncome(payroll.getTotalIncome())
                .totalDeduction(payroll.getTotalDeduction())
                .bonus(payroll.getBonus())
                .advance(payroll.getAdvance())
                .finalSalary(payroll.getFinalSalary())
                .status(payroll.getStatus())
                .build();
    }

    private LocalDate[] getPayCycleRange(Group group, int month, int year) {
        LocalDate startDate, endDate;
        int mode = group.getPayCycleMode() != null ? group.getPayCycleMode() : 1;

        if (mode == 1) { // 1 - End
            YearMonth ym = YearMonth.of(year, month);
            startDate = ym.atDay(1);
            endDate = ym.atEndOfMonth();
        } else if (mode == 2) { // 11 - 10
            LocalDate currentMonth10 = LocalDate.of(year, month, 10);
            LocalDate prevMonth11 = currentMonth10.minusMonths(1).withDayOfMonth(11);
            startDate = prevMonth11;
            endDate = currentMonth10;
        } else { // Custom
            int startDay = group.getDateStart() != null ? group.getDateStart() : 1;
            int endDay = group.getDateEnd() != null ? group.getDateEnd() : 30;

            LocalDate currentTarget = LocalDate.of(year, month, 1);
            LocalDate end = currentTarget.withDayOfMonth(Math.min(endDay, currentTarget.lengthOfMonth()));
            LocalDate start = currentTarget.minusMonths(1)
                    .withDayOfMonth(Math.min(startDay, currentTarget.minusMonths(1).lengthOfMonth()));
            startDate = start;
            endDate = end;
        }
        return new LocalDate[] { startDate, endDate };
    }

    private BigDecimal getPenaltyAmount(int value, List<DeductionTier> tiers) {
        // Find tier where min <= value <= max
        for (DeductionTier tier : tiers) {
            int min = tier.getMinValue() != null ? tier.getMinValue() : 0;
            int max = tier.getMaxValue() != null ? tier.getMaxValue() : Integer.MAX_VALUE;
            if (value >= min && value <= max) {
                return tier.getAmount() != null ? tier.getAmount() : BigDecimal.ZERO;
            }
        }
        return BigDecimal.ZERO;
    }
}
