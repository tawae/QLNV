package com.example.demo.service;

import com.example.demo.exception.BadRequestException;
import com.example.demo.exception.DuplicateResourceException;
import com.example.demo.exception.InsufficientPermissionException;
import com.example.demo.exception.ResourceNotFoundException;
import com.example.demo.dto.UpdateGroupMemberRequest;
import com.example.demo.model.*;
import com.example.demo.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.example.demo.dto.GroupMemberResponse;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class GroupService {

    private final GroupRepository groupRepository;
    private final GroupMemberRepository groupMemberRepository;
    private final DeductionRuleRepository deductionRuleRepository;
    private final DeductionTierRepository deductionTierRepository;
    private final AccountRepository accountRepository;
    private final PermissionService permissionService;
    private final CompanyRepository companyRepository;
    private final RoleRepository roleRepository;
    private final PositionRepository positionRepository;

    /**
     * Create new group (requires company admin, creator becomes group admin)
     */
    @Transactional
    public com.example.demo.dto.GroupResponse createGroup(
            com.example.demo.dto.CreateGroupRequest request, Long requesterId) {
        log.info("Creating group '{}' in company {} by account {}",
                request.getGroupName(), request.getCompanyId(), requesterId);

        // 1. Load and validate company
        Company company = companyRepository.findById(request.getCompanyId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Không tìm thấy company với ID: " + request.getCompanyId()));

        // 2. Permission check: must be company admin to create groups
        permissionService.requireCompanyAdmin(requesterId, company.getId());

        // 3. Create group
        Group group = Group.builder()
                .company(company)
                .groupName(request.getGroupName())
                .workStartTime(request.getWorkStartTime())
                .workEndTime(request.getWorkEndTime())
                .workDays(request.getWorkDays())
                .payCycleMode(request.getPayCycleMode())
                .dateStart(request.getDateStart())
                .dateEnd(request.getDateEnd())
                .createdBy(requesterId)
                .createdDate(java.time.LocalDateTime.now())
                .build();

        Group savedGroup = groupRepository.save(group);
        log.info("Group created - ID: {}, Name: {}", savedGroup.getId(), savedGroup.getGroupName());

        // 4. Auto-add creator as group admin member
        Account creator = accountRepository.findById(requesterId)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found"));

        GroupMember adminMember = GroupMember.builder()
                .group(savedGroup)
                .account(creator)
                .isGroupAdmin(true)
                .salaryBasic(java.math.BigDecimal.ZERO)
                .allowance(java.math.BigDecimal.ZERO)
                .isDailySalary(false)
                .build();

        groupMemberRepository.save(adminMember);
        log.info("Creator auto-added as group admin - Account ID: {}", requesterId);

        // 5. Return DTO
        return com.example.demo.dto.GroupResponse.builder()
                .id(savedGroup.getId())
                .companyId(company.getId())
                .groupName(savedGroup.getGroupName())
                .createdBy(requesterId)
                .createdDate(savedGroup.getCreatedDate())
                .workStartTime(savedGroup.getWorkStartTime())
                .workEndTime(savedGroup.getWorkEndTime())
                .workDays(savedGroup.getWorkDays())
                .payCycleMode(savedGroup.getPayCycleMode())
                .dateStart(savedGroup.getDateStart())
                .dateEnd(savedGroup.getDateEnd())
                .build();
    }

    public Group updateGroup(Long id, Group groupDetails) {
        log.info("Updating group with ID: {}", id);

        Group group = groupRepository.findById(id)
                .orElseThrow(() -> {
                    log.warn("Group update failed - Group not found with ID: {}", id);
                    return new ResourceNotFoundException("Không tìm thấy group với ID: " + id);
                });

        try {
            group.setGroupName(groupDetails.getGroupName());
            group.setPayCycleMode(groupDetails.getPayCycleMode());
            group.setDateStart(groupDetails.getDateStart());
            group.setDateEnd(groupDetails.getDateEnd());
            group.setWorkDays(groupDetails.getWorkDays());
            group.setWorkStartTime(groupDetails.getWorkStartTime());
            group.setWorkEndTime(groupDetails.getWorkEndTime());

            Group updatedGroup = groupRepository.save(group);
            log.info("Group updated successfully - ID: {}, Name: {}", updatedGroup.getId(),
                    updatedGroup.getGroupName());
            return updatedGroup;
        } catch (Exception e) {
            log.error("Error updating group with ID: {}", id, e);
            throw e;
        }
    }

    // @Transactional
    // public GroupMember addMember(GroupMember member) {
    // // Extract IDs for logging (entities should already be set)
    // Long groupId = member.getGroup() != null ? member.getGroup().getId() : null;
    // Long accountId = member.getAccount() != null ? member.getAccount().getId() :
    // null;

    // log.info("Adding member - Account ID: {} to Group ID: {}", accountId,
    // groupId);

    // if (groupMemberRepository.existsByGroupAndAccount(member.getGroup(),
    // member.getAccount())) {
    // log.warn("Add member failed - Member already exists in group. Account ID: {},
    // Group ID: {}",
    // accountId, groupId);
    // throw new DuplicateResourceException("Thành viên đã tồn tại trong group");
    // }

    // try {
    // GroupMember savedMember = groupMemberRepository.save(member);
    // log.info("Member added successfully - Account ID: {} to Group ID: {}",
    // accountId, groupId);
    // return savedMember;
    // } catch (Exception e) {
    // log.error("Error adding member - Account ID: {}, Group ID: {}", accountId,
    // groupId, e);
    // throw e;
    // }
    // }

    /**
     * Add member to group with permission check (for API use)
     */
    // @Transactional
    // public GroupMember addMemberToGroup(Long groupId, Long targetAccountId,
    // String role, Long requesterId) {
    // log.info("Adding member {} to group {} with role {} by account: {}",
    // targetAccountId, groupId, role, requesterId);

    // Group group = groupRepository.findById(groupId)
    // .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy group với
    // ID: " + groupId));

    // // Permission check: require company admin or group admin
    // permissionService.requireGroupAdmin(requesterId, groupId);

    // Account account = accountRepository.findById(targetAccountId)
    // .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy account với
    // ID: " + targetAccountId));

    // // Check if already a member
    // if (groupMemberRepository.existsByGroupAndAccount(group, account)) {
    // throw new DuplicateResourceException("Thành viên đã tồn tại trong group");
    // }

    // boolean isAdmin = "ADMIN".equalsIgnoreCase(role);
    // GroupMember member = GroupMember.builder()
    // .group(group)
    // .account(account)
    // .isGroupAdmin(isAdmin)
    // .salaryBasic(java.math.BigDecimal.ZERO)
    // .allowance(java.math.BigDecimal.ZERO)
    // .isDailySalary(false)
    // .build();

    // GroupMember saved = groupMemberRepository.save(member);
    // log.info("Member added to group - Account ID: {}, Group ID: {}",
    // targetAccountId, groupId);

    // return saved;
    // }

    public DeductionRule addRule(DeductionRule rule) {
        log.info("Adding deduction rule to Group ID: {}", rule.getGroupId());

        try {
            DeductionRule savedRule = deductionRuleRepository.save(rule);
            log.info("Deduction rule added successfully - Rule ID: {} for Group ID: {}",
                    savedRule.getId(), rule.getGroupId());
            return savedRule;
        } catch (Exception e) {
            log.error("Error adding deduction rule to Group ID: {}", rule.getGroupId(), e);
            throw e;
        }
    }

    public DeductionTier addTier(DeductionTier tier) {
        log.info("Adding deduction tier for Rule ID: {}", tier.getRuleId());

        try {
            DeductionTier savedTier = deductionTierRepository.save(tier);
            log.info("Deduction tier added successfully - Tier ID: {} for Rule ID: {}",
                    savedTier.getId(), tier.getRuleId());
            return savedTier;
        } catch (Exception e) {
            log.error("Error adding deduction tier for Rule ID: {}", tier.getRuleId(), e);
            throw e;
        }
    }

    public List<Group> getGroupsByCompany(Long companyId) {
        log.info("Fetching groups for company ID: {}", companyId);
        return groupRepository.findByCompanyId(companyId);
    }

    /**
     * Get group by ID with permission check
     */
    public Group getGroupById(Long id, Long requesterId) {
        log.info("Fetching group ID: {} by account: {}", id, requesterId);

        Group group = groupRepository.findById(id)
                .orElseThrow(() -> {
                    log.warn("Group not found with ID: {}", id);
                    return new ResourceNotFoundException("Không tìm thấy group với ID: " + id);
                });

        // Permission check: must be company admin or group member
        boolean isCompanyAdmin = permissionService.isCompanyAdmin(requesterId, group.getCompany().getId());

        if (!isCompanyAdmin) {
            // Check if requester is group member
            Account account = accountRepository.findById(requesterId)
                    .orElseThrow(() -> new ResourceNotFoundException("Account not found"));
            boolean isGroupMember = groupMemberRepository.existsByGroupAndAccount(group, account);

            if (!isGroupMember) {
                throw new InsufficientPermissionException("Bạn không có quyền xem group này");
            }
        }

        return group;
    }

    /**
     * Delete group
     */
    @Transactional
    public void deleteGroup(Long id, Long requesterId) {
        log.info("Deleting group ID: {} by account: {}", id, requesterId);

        // Check if group exists and get company ID
        Group group = groupRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy group với ID: " + id));

        // Require company admin permission (group admin can't delete group)
        permissionService.requireCompanyAdmin(requesterId, group.getCompanyId());

        groupRepository.deleteById(id);
        log.info("Group deleted successfully - ID: {}", id);
    }

    /**
     * Get all group members with account details
     */
    public List<GroupMemberResponse> getGroupMembers(Long groupId, Long requesterId) {
        log.info("Fetching members for group ID: {} by account: {}", groupId, requesterId);

        Group group = groupRepository.findById(groupId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy group với ID: " + groupId));

        Account requester = accountRepository.findById(requesterId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy account với ID: " + requesterId));

        // Check if requester is company admin or group member
        boolean isCompanyAdmin = permissionService.isCompanyAdmin(requesterId, group.getCompany().getId());
        boolean isGroupMember = groupMemberRepository.existsByGroupAndAccount(group, requester);

        if (!isCompanyAdmin && !isGroupMember) {
            log.warn("Access denied - Account {} is not a member of group {}", requesterId, groupId);
            throw new InsufficientPermissionException("Không có quyền truy cập");
        }
        List<GroupMember> members = groupMemberRepository.findByGroup(group);

        return members.stream().map(member -> {
            Account account = member.getAccount();
            return GroupMemberResponse.builder()
                    .id(member.getId())
                    .groupId(member.getGroup().getId())
                    .accountId(account.getId())
                    .email(account.getEmail())
                    .fullName(account.getFullName())
                    .roleId(member.getRole() != null ? member.getRole().getId() : null)
                    .positionId(member.getPosition() != null ? member.getPosition().getId() : null)
                    .salaryBasic(member.getSalaryBasic())
                    .allowance(member.getAllowance())
                    .isDailySalary(member.isDailySalary())
                    .isGroupAdmin(member.getIsGroupAdmin())
                    .build();
        }).collect(java.util.stream.Collectors.toList());
    }

    /**
     * Update group member details
     */
    @Transactional
    public GroupMember updateGroupMember(Long groupId, Long memberId, Long requesterId,
            UpdateGroupMemberRequest request) {
        log.info("Updating group member - Member ID: {}, Group ID: {} by account: {}", memberId, groupId, requesterId);

        // Permission check: require group admin
        permissionService.requireGroupAdmin(requesterId, groupId);

        GroupMember member = groupMemberRepository.findById(memberId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy member với ID: " + memberId));

        if (!member.getGroup().getId().equals(groupId)) {
            throw new BadRequestException("Member không thuộc group này");
        }

        member.setSalaryBasic(request.getSalaryBasic());
        member.setAllowance(request.getAllowance());

        if (request.getRoleId() != null) {
            // TODO: Load Role entity and set - for now skip if not critical
            Role role = roleRepository.findById(request.getRoleId()).orElse(null);
            member.setRole(role);
        }
        if (request.getPositionId() != null) {
            // TODO: Load Position entity and set - for now skip if not critical
            Position position = positionRepository.findById(request.getPositionId()).orElse(null);
            member.setPosition(position);
        }
        if (request.getIsGroupAdmin() != null) {
            member.setIsGroupAdmin(request.getIsGroupAdmin());
        }
        if (request.getIsDailySalary() != null) {
            member.setDailySalary(request.getIsDailySalary());
        }

        GroupMember updated = groupMemberRepository.save(member);
        log.info("Group member updated - Member ID: {}", memberId);

        return updated;
    }

    /**
     * Remove member from group
     */
    @Transactional
    public void removeMember(Long groupId, Long memberId, Long requesterId) {
        log.info("Removing member ID: {} from group ID: {} by account: {}", memberId, groupId, requesterId);

        // Permission check: require group admin
        permissionService.requireGroupAdmin(requesterId, groupId);

        GroupMember member = groupMemberRepository.findById(memberId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy member với ID: " + memberId));

        if (!member.getGroup().getId().equals(groupId)) {
            throw new BadRequestException("Member không thuộc group này");
        }

        groupMemberRepository.deleteById(memberId);
        log.info("Member removed successfully - Member ID: {}", memberId);
    }

    /**
     * Invite member to group by email (matches CompanyController pattern)
     */
    @Transactional
    public GroupMemberResponse inviteMember(Long groupId, String email, Boolean isGroupAdmin,
            Long requesterId) {
        log.info("Inviting {} to group {} as admin={} by account: {}", email, groupId, isGroupAdmin, requesterId);

        Group group = groupRepository.findById(groupId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy group với ID: " + groupId));

        // Permission check: require group admin
        permissionService.requireGroupAdmin(requesterId, groupId);

        // Find account by email
        Account account = accountRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản với email: " + email));

        // Check if already a member
        if (groupMemberRepository.existsByGroupAndAccount(group, account)) {
            throw new DuplicateResourceException("Người dùng đã là thành viên của group");
        }

        GroupMember member = GroupMember.builder()
                .group(group)
                .account(account)
                .isGroupAdmin(isGroupAdmin != null ? isGroupAdmin : false)
                .salaryBasic(java.math.BigDecimal.ZERO)
                .allowance(java.math.BigDecimal.ZERO)
                .isDailySalary(false)
                .build();

        GroupMember saved = groupMemberRepository.save(member);
        log.info("Member invited to group - Account ID: {}, Group ID: {}", account.getId(), groupId);

        return GroupMemberResponse.builder()
                .id(saved.getId())
                .groupId(groupId)
                .accountId(account.getId())
                .email(account.getEmail())
                .fullName(account.getFullName())
                .isGroupAdmin(saved.getIsGroupAdmin())
                .build();
    }

    /**
     * Update member role (promote/demote admin) - matches CompanyController pattern
     */
    @Transactional
    public GroupMemberResponse updateMemberRole(Long groupId, Long memberId, Boolean isGroupAdmin,
            Long requesterId) {
        log.info("Updating role for member {} in group {} to admin={} by account: {}", memberId, groupId, isGroupAdmin,
                requesterId);

        Group group = groupRepository.findById(groupId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy group với ID: " + groupId));

        // Permission check: require company admin (higher privilege for role changes)
        permissionService.requireCompanyAdmin(requesterId, group.getCompanyId());

        GroupMember member = groupMemberRepository.findById(memberId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy member với ID: " + memberId));

        if (!member.getGroup().getId().equals(groupId)) {
            throw new BadRequestException("Member không thuộc group này");
        }

        member.setIsGroupAdmin(isGroupAdmin);
        GroupMember updated = groupMemberRepository.save(member);

        Account account = updated.getAccount();
        log.info("Member role updated - Member ID: {}, isGroupAdmin: {}", memberId, isGroupAdmin);

        return GroupMemberResponse.builder()
                .id(updated.getId())
                .groupId(groupId)
                .accountId(account.getId())
                .email(account.getEmail())
                .fullName(account.getFullName())
                .isGroupAdmin(updated.getIsGroupAdmin())
                .build();
    }

    /**
     * Legacy: Promote account to group admin (deprecated - use updateMemberRole
     * instead)
     */
    // @Transactional
    // public GroupMember promoteToGroupAdmin(Long groupId, Long targetAccountId,
    // Long requesterId) {
    // log.info("Promoting account {} to admin of group {} by account: {}",
    // targetAccountId, groupId, requesterId);

    // Group group = groupRepository.findById(groupId)
    // .orElseThrow(() -> new ResourceNotFoundException("Group not found"));

    // // Permission check: require company admin
    // permissionService.requireCompanyAdmin(requesterId, group.getCompanyId());

    // Account account = accountRepository.findById(targetAccountId)
    // .orElseThrow(() -> new ResourceNotFoundException("Account not found"));

    // GroupMember member = groupMemberRepository.findByGroupAndAccount(group,
    // account)
    // .orElseThrow(() -> new ResourceNotFoundException(
    // "Không tìm thấy member trong group - Account ID: " + targetAccountId));

    // member.setIsGroupAdmin(true);
    // GroupMember updated = groupMemberRepository.save(member);
    // log.info("Account {} promoted to group admin successfully", targetAccountId);

    // return updated;
    // }
}
