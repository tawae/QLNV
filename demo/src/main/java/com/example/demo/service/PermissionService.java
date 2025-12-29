package com.example.demo.service;

import com.example.demo.exception.InsufficientPermissionException;
import com.example.demo.model.Account;
import com.example.demo.model.Company;
import com.example.demo.model.CompanyMember;
import com.example.demo.model.Group;
import com.example.demo.model.GroupMember;
import com.example.demo.repository.AccountRepository;
import com.example.demo.repository.CompanyMemberRepository;
import com.example.demo.repository.CompanyRepository;
import com.example.demo.repository.GroupMemberRepository;
import com.example.demo.repository.GroupRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class PermissionService {

    private final CompanyRepository companyRepository;
    private final CompanyMemberRepository companyMemberRepository;
    private final GroupRepository groupRepository;
    private final GroupMemberRepository groupMemberRepository;
    private final AccountRepository accountRepository;

    /**
     * Check if user owns the company
     */
    public boolean isCompanyOwner(Long accountId, Long companyId) {
        return companyRepository.findById(companyId)
                .map(company -> company.getOwnerId().equals(accountId))
                .orElse(false);
    }

    /**
     * Check if user is a company admin (includes owner)
     */
    public boolean isCompanyAdmin(Long accountId, Long companyId) {
        // Owner is always admin
        if (isCompanyOwner(accountId, companyId)) {
            log.debug("Account {} is owner of company {} - isAdmin: true", accountId, companyId);
            return true;
        }

        // Check CompanyMember admin status using entity relationships
        Optional<Company> companyOpt = companyRepository.findById(companyId);
        Optional<Account> accountOpt = accountRepository.findById(accountId);

        if (companyOpt.isEmpty() || accountOpt.isEmpty()) {
            return false;
        }

        Optional<CompanyMember> memberOpt = companyMemberRepository.findByCompanyAndAccount(
                companyOpt.get(), accountOpt.get());
        boolean isAdmin = memberOpt.map(CompanyMember::getIsAdmin).orElse(false);
        log.debug("Account {} CompanyMember for company {} - found: {}, isAdmin: {}",
                accountId, companyId, memberOpt.isPresent(), isAdmin);

        return isAdmin;
    }

    /**
     * Check if user is a group admin
     */
    public boolean isGroupAdmin(Long accountId, Long groupId) {
        // First check if user is company admin (company admins can manage all groups)
        Optional<Group> groupOpt = groupRepository.findById(groupId);
        if (groupOpt.isPresent()) {
            Long companyId = groupOpt.get().getCompanyId();
            if (isCompanyAdmin(accountId, companyId)) {
                return true;
            }
        }

        // Check GroupMember admin status using entity relationships
        Optional<Account> accountOpt = accountRepository.findById(accountId);
        if (groupOpt.isEmpty() || accountOpt.isEmpty()) {
            return false;
        }

        Optional<GroupMember> memberOpt = groupMemberRepository.findByGroupAndAccount(
                groupOpt.get(), accountOpt.get());
        return memberOpt.map(GroupMember::getIsGroupAdmin).orElse(false);
    }

    /**
     * Check if user can view salary information
     */
    public boolean canViewSalary(Long accountId, Long targetAccountId, Long groupId) {
        // Can always view own salary
        if (accountId.equals(targetAccountId)) {
            return true;
        }

        // Group admins can view salaries in their group
        if (isGroupAdmin(accountId, groupId)) {
            return true;
        }

        // Company admins can view all salaries
        Optional<Group> groupOpt = groupRepository.findById(groupId);
        if (groupOpt.isPresent()) {
            return isCompanyAdmin(accountId, groupOpt.get().getCompanyId());
        }

        return false;
    }

    /**
     * Check if user can manage a group (edit members, settings, etc.)
     */
    public boolean canManageGroup(Long accountId, Long groupId) {
        return isGroupAdmin(accountId, groupId);
    }

    /**
     * Check if user can approve leave requests
     */
    public boolean canApproveLeave(Long accountId, Long groupId) {
        return isGroupAdmin(accountId, groupId);
    }

    /**
     * Require company owner permission or throw exception
     */
    public void requireCompanyOwner(Long accountId, Long companyId) {
        if (!isCompanyOwner(accountId, companyId)) {
            log.warn("Permission denied - User {} is not owner of company {}", accountId, companyId);
            throw new InsufficientPermissionException("Chỉ chủ sở hữu company mới có quyền thực hiện thao tác này");
        }
    }

    /**
     * Require company admin permission or throw exception
     */
    public void requireCompanyAdmin(Long accountId, Long companyId) {
        if (!isCompanyAdmin(accountId, companyId)) {
            log.warn("Permission denied - User {} is not admin of company {}", accountId, companyId);
            throw new InsufficientPermissionException("Bạn không có quyền quản trị company này");
        }
    }

    /**
     * Require group admin permission or throw exception
     */
    public void requireGroupAdmin(Long accountId, Long groupId) {
        if (!isGroupAdmin(accountId, groupId)) {
            log.warn("Permission denied - User {} is not admin of group {}", accountId, groupId);
            throw new InsufficientPermissionException("Bạn không có quyền quản trị group này");
        }
    }

    /**
     * Get company ID from group ID
     */
    public Long getCompanyIdFromGroup(Long groupId) {
        return groupRepository.findById(groupId)
                .map(Group::getCompanyId)
                .orElse(null);
    }
}
