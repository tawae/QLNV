package com.example.demo.service;

import com.example.demo.dto.CreateLeaveRequest;
import com.example.demo.dto.LeaveResponse;
import com.example.demo.dto.UpdateLeaveRequest;
import com.example.demo.exception.BadRequestException;
import com.example.demo.exception.InsufficientPermissionException;
import com.example.demo.exception.ResourceNotFoundException;
import com.example.demo.model.Account;
import com.example.demo.model.LeaveRequest;
import com.example.demo.repository.AccountRepository;
import com.example.demo.repository.LeaveRequestRepository;
import com.example.demo.service.PermissionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class LeaveService {
    private final LeaveRequestRepository leaveRequestRepository;
    private final AccountRepository accountRepository;
    private final PermissionService permissionService;

    /**
     * Create new leave request
     */
    public LeaveResponse createLeave(CreateLeaveRequest request, Long accountId) {
        log.info("Creating leave request for account: {}", accountId);

        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy account"));

        // Calculate total days
        int totalDays = (int) ChronoUnit.DAYS.between(request.getStartDate(), request.getEndDate()) + 1;

        LeaveRequest leave = LeaveRequest.builder()
                .account(account)
                .startDate(request.getStartDate())
                .endDate(request.getEndDate())
                .totalDays(totalDays)
                .reason(request.getReason())
                .type(request.getType())
                .status(LeaveRequest.LeaveStatus.PENDING)
                .createdDate(LocalDate.now())
                .build();

        LeaveRequest saved = leaveRequestRepository.save(leave);
        log.info("Leave request created - ID: {}", saved.getId());

        // Return DTO instead of entity
        return mapToLeaveResponse(saved);
    }

    /**
     * Get leave by ID with permission check
     */
    public LeaveResponse getLeaveById(Long id, Long requesterId) {
        log.info("Fetching leave ID: {} by account: {}", id, requesterId);

        LeaveRequest leave = leaveRequestRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy leave request với ID: " + id));

        // Permission check: can view if owner OR company admin
        if (!leave.getAccount().getId().equals(requesterId)) {
            // Check if requester is company admin
            // For now, we'll just deny access
            throw new InsufficientPermissionException("Bạn không có quyền xem leave request này");
        }

        return mapToLeaveResponse(leave);
    }

    /**
     * Update leave request (approval/rejection)
     */
    @Transactional
    public LeaveRequest updateLeave(Long id, UpdateLeaveRequest request, Long requesterId) {
        log.info("Updating leave ID: {} by account: {}", id, requesterId);

        LeaveRequest leave = leaveRequestRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy leave request với ID: " + id));

        // Permission check: creator can update if PENDING, admins can always update
        boolean isCreator = leave.getAccount().getId().equals(requesterId);
        boolean isPending = leave.getStatus() == LeaveRequest.LeaveStatus.PENDING;

        if (!isCreator || !isPending) {
            // Only allow if requester is admin (simplified for now)
            throw new InsufficientPermissionException("Bạn không có quyền cập nhật leave request này");
        }

        // Update fields
        if (request.getStatus() != null) {
            leave.setStatus(LeaveRequest.LeaveStatus.valueOf(request.getStatus()));
        }

        if (request.getApproverNote() != null) {
            leave.setApproverNote(request.getApproverNote());
        }

        LeaveRequest updated = leaveRequestRepository.save(leave);
        log.info("Leave request updated - ID: {}", id);

        return updated;
    }

    /**
     * Delete leave request (creator only, if PENDING)
     */
    @Transactional
    public void deleteLeave(Long id, Long requesterId) {
        log.info("Deleting leave ID: {} by account: {}", id, requesterId);

        LeaveRequest leave = leaveRequestRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy leave request với ID: " + id));

        // Only creator can delete, and only if PENDING
        if (!leave.getAccount().getId().equals(requesterId)) {
            throw new InsufficientPermissionException("Chỉ người tạo mới có thể xóa leave request");
        }

        if (leave.getStatus() != LeaveRequest.LeaveStatus.PENDING) {
            throw new InsufficientPermissionException("Chỉ có thể xóa leave request đang ở trạng thái PENDING");
        }

        leaveRequestRepository.deleteById(id);
        log.info("Leave request deleted - ID: {}", id);
    }

    /**
     * Get all leaves for an account with permission check
     * - Owner can always view own leaves
     * - Group admin can view leaves of group members
     */
    public List<LeaveResponse> getLeavesByAccount(Long accountId, Long requesterId, Long groupId) {
        log.info("Fetching leaves for account: {} by requester: {}, groupId: {}", accountId, requesterId, groupId);

        // Validate inputs
        if (accountId == null) {
            throw new BadRequestException("Account ID is required");
        }

        if (requesterId == null) {
            throw new BadRequestException("Requester ID is required");
        }

        // Verify account exists
        if (!accountRepository.existsById(accountId)) {
            throw new ResourceNotFoundException("Không tìm thấy account với ID: " + accountId);
        }

        // Permission check: Owner can always view own leaves
        if (!accountId.equals(requesterId)) {
            // If groupId is provided, check if requester is group admin
            if (groupId != null && permissionService.isGroupAdmin(requesterId, groupId)) {
                log.info("Requester {} is group admin for group {}, allowing view", requesterId, groupId);
                // Admin can view - proceed
            } else {
                throw new InsufficientPermissionException(
                        "Bạn không có quyền xem danh sách nghỉ phép của người này. " +
                                "Nếu bạn là admin group, hãy cung cấp groupId.");
            }
        }

        // Fetch and map to DTOs
        List<LeaveRequest> leaves = leaveRequestRepository.findByAccountId(accountId);

        return leaves.stream()
                .map(this::mapToLeaveResponse)
                .collect(java.util.stream.Collectors.toList());
    }

    /**
     * Helper: Map LeaveRequest entity to LeaveResponse DTO
     */
    private LeaveResponse mapToLeaveResponse(LeaveRequest leave) {
        return LeaveResponse.builder()
                .id(leave.getId())
                .accountId(leave.getAccountId())
                .type(leave.getLeaveType()) // DTO uses 'type' field
                .startDate(leave.getStartDate())
                .endDate(leave.getEndDate())
                .reason(leave.getReason())
                .status(leave.getStatus() != null ? leave.getStatus().name() : null)
                .build();
    }

}
