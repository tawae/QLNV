package com.example.demo.controller;

import com.example.demo.dto.CreateLeaveRequest;
import com.example.demo.dto.LeaveResponse;
import com.example.demo.dto.UpdateLeaveRequest;
import com.example.demo.model.LeaveRequest;
import com.example.demo.repository.AccountRepository;
import com.example.demo.service.LeaveService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/leave")
@RequiredArgsConstructor
public class LeaveController {
    private final LeaveService leaveService;
    private final AccountRepository accountRepository;

    /**
     * Create new leave request
     */
    @PostMapping
    public ResponseEntity<LeaveResponse> createLeave(
            @Valid @RequestBody CreateLeaveRequest request,
            Authentication authentication) {
        Long accountId = getAccountId(authentication);
        LeaveResponse created = leaveService.createLeave(request, accountId);
        return ResponseEntity.ok(created);
    }

    /**
     * Get leave by ID
     */
    @GetMapping("/{id}")
    public ResponseEntity<LeaveResponse> getLeaveById(
            @PathVariable Long id,
            Authentication authentication) {
        Long accountId = getAccountId(authentication);
        LeaveResponse leave = leaveService.getLeaveById(id, accountId);
        return ResponseEntity.ok(leave);
    }

    /**
     * Get all leaves for an account (with permission check)
     * - User can view their own leaves
     * - Group admin can view leaves of group members (requires groupId)
     */
    @GetMapping
    public ResponseEntity<List<LeaveResponse>> getLeavesByAccount(
            @RequestParam Long accountId,
            @RequestParam(required = false) Long groupId,
            Authentication authentication) {
        Long requesterId = getAccountId(authentication);
        List<LeaveResponse> leaves = leaveService.getLeavesByAccount(accountId, requesterId, groupId);
        return ResponseEntity.ok(leaves);
    }

    /**
     * Update leave (admin or creator if pending)
     */
    @PutMapping("/{id}")
    public ResponseEntity<LeaveRequest> updateLeave(
            @PathVariable Long id,
            @Valid @RequestBody UpdateLeaveRequest request,
            Authentication authentication) {
        Long accountId = getAccountId(authentication);
        LeaveRequest updated = leaveService.updateLeave(id, request, accountId);
        return ResponseEntity.ok(updated);
    }

    /**
     * Delete leave (creator only if pending)
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> deleteLeave(
            @PathVariable Long id,
            Authentication authentication) {
        Long accountId = getAccountId(authentication);
        leaveService.deleteLeave(id, accountId);
        return ResponseEntity.ok(Map.of("message", "Leave request deleted successfully"));
    }

    private Long getAccountId(Authentication authentication) {
        String email = ((UserDetails) authentication.getPrincipal()).getUsername();
        return accountRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"))
                .getId();
    }
}
