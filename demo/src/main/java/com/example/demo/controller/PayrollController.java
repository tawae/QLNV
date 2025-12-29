package com.example.demo.controller;

import com.example.demo.dto.PayrollResponse;
import com.example.demo.model.Payroll;
import com.example.demo.repository.AccountRepository;
import com.example.demo.service.PayrollService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/payroll")
@RequiredArgsConstructor
public class PayrollController {
    private final PayrollService payrollService;
    private final AccountRepository accountRepository;

    @PostMapping("/calculate")
    public ResponseEntity<List<Payroll>> calculatePayroll(
            @RequestParam Long groupId,
            @RequestParam int month,
            @RequestParam int year) {
        System.out.println("Payroll calculated successfully");
        return ResponseEntity.ok(payrollService.calculatePayroll(groupId, month, year));
    }

    /**
     * Get payroll list by group and period (with permission check)
     */
    @GetMapping("/group/{groupId}")
    public ResponseEntity<List<PayrollResponse>> getPayrollByGroup(
            @PathVariable Long groupId,
            @RequestParam int month,
            @RequestParam int year,
            Authentication authentication) {
        Long requesterId = getAccountId(authentication);
        List<PayrollResponse> payrolls = payrollService.getPayrollByGroupAndPeriod(
                groupId, month, year, requesterId);
        return ResponseEntity.ok(payrolls);
    }

    private Long getAccountId(Authentication authentication) {
        String email = ((UserDetails) authentication.getPrincipal()).getUsername();
        return accountRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"))
                .getId();
    }
}
