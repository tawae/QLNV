package com.example.demo.service;

import com.example.demo.dto.CompanyMemberResponse;
import com.example.demo.exception.DuplicateResourceException;
import com.example.demo.exception.InsufficientPermissionException;
import com.example.demo.exception.ResourceNotFoundException;
import com.example.demo.model.Account;
import com.example.demo.model.Company;
import com.example.demo.model.CompanyMember;
import com.example.demo.repository.AccountRepository;
import com.example.demo.repository.CompanyMemberRepository;
import com.example.demo.repository.CompanyRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class CompanyService {

    private final CompanyRepository companyRepository;
    private final CompanyMemberRepository companyMemberRepository;
    private final AccountRepository accountRepository;
    private final PermissionService permissionService;

    /**
     * Get company by ID
     */
    public Company getCompany(Long companyId, Long requesterId) {
        log.info("Fetching company details for ID: {} by account: {}", companyId, requesterId);

        Company company = companyRepository.findById(companyId)
                .orElseThrow(() -> {
                    log.warn("Company not found with ID: {}", companyId);
                    return new ResourceNotFoundException("Không tìm thấy company với ID: " + companyId);
                });

        Account requester = accountRepository.findById(requesterId)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found"));

        // Check if requester has access to this company
        boolean isAdmin = permissionService.isCompanyAdmin(requesterId, companyId);
        log.info("DEBUG - Account {} isCompanyAdmin for company {}: {}", requesterId, companyId, isAdmin);

        if (!isAdmin) {
            // Non-admins can only view if they're members
            boolean isMember = companyMemberRepository.existsByCompanyAndAccount(company, requester);
            log.info("DEBUG - Account {} isMember of company {}: {}", requesterId, companyId, isMember);

            if (!isMember) {
                log.warn("Access denied - Account {} is not a member of company {}", requesterId, companyId);
                throw new InsufficientPermissionException("Bạn không có quyền xem company này");
            }
        }

        return company;
    }

    /**
     * Update company information
     */
    @Transactional
    public Company updateCompany(Long companyId, String newName, Long requesterId) {
        log.info("Updating company ID: {} by account: {}", companyId, requesterId);

        permissionService.requireCompanyAdmin(requesterId, companyId);

        Company company = companyRepository.findById(companyId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy company với ID: " + companyId));

        company.setName(newName);
        Company updated = companyRepository.save(company);
        log.info("Company updated successfully - ID: {}, New name: {}", companyId, newName);

        return updated;
    }

    /**
     * Delete company
     */
    @Transactional
    public void deleteCompany(Long companyId, Long requesterId) {
        log.info("Deleting company ID: {} by account: {}", companyId, requesterId);

        permissionService.requireCompanyOwner(requesterId, companyId);

        companyRepository.deleteById(companyId);
        log.info("Company deleted successfully - ID: {}", companyId);
    }

    /**
     * Invite member to company
     */
    @Transactional
    public CompanyMemberResponse inviteMember(Long companyId, String email, Boolean isAdmin, Long requesterId) {
        log.info("Inviting member {} to company ID: {} by account: {}", email, companyId, requesterId);

        permissionService.requireCompanyAdmin(requesterId, companyId);

        Company company = companyRepository.findById(companyId)
                .orElseThrow(() -> new ResourceNotFoundException("Company not found"));

        // Find account by email
        Account account = accountRepository.findByEmail(email)
                .orElseThrow(() -> {
                    log.warn("Invite failed - Account not found with email: {}", email);
                    return new ResourceNotFoundException("Không tìm thấy tài khoản với email: " + email);
                });

        // Check if already a member
        if (companyMemberRepository.existsByCompanyAndAccount(company, account)) {
            log.warn("Invite failed - Account {} already a member of company {}", account.getId(), companyId);
            throw new DuplicateResourceException("Người dùng đã là thành viên của company");
        }

        // Only owner can invite admins
        if (Boolean.TRUE.equals(isAdmin) && !permissionService.isCompanyOwner(requesterId, companyId)) {
            log.warn("Permission denied - Non-owner {} tried to invite admin to company {}", requesterId, companyId);
            throw new InsufficientPermissionException("Chỉ chủ sở hữu mới có thể mời admin");
        }

        CompanyMember member = CompanyMember.builder()
                .company(company)
                .account(account)
                .isAdmin(isAdmin != null ? isAdmin : false)
                .joinedDate(LocalDate.now())
                .status("ACTIVE")
                .build();

        CompanyMember saved = companyMemberRepository.save(member);
        log.info("Member invited successfully - Account ID: {}, Company ID: {}, Is Admin: {}",
                account.getId(), companyId, isAdmin);

        // Return DTO to prevent password exposure
        return CompanyMemberResponse.builder()
                .id(saved.getId())
                .accountId(account.getId())
                .email(account.getEmail())
                .fullName(account.getFullName())
                .isAdmin(saved.getIsAdmin())
                .status(saved.getStatus())
                .joinedDate(saved.getJoinedDate() != null ? saved.getJoinedDate().toString() : null)
                .build();
    }

    /**
     * Get all company members
     */
    public List<CompanyMemberResponse> getCompanyMembers(Long companyId, Long requesterId) {
        log.info("Fetching company members for ID: {} by account: {}", companyId, requesterId);

        Company company = companyRepository.findById(companyId)
                .orElseThrow(() -> new ResourceNotFoundException("Company not found"));

        Account requester = accountRepository.findById(requesterId)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found"));

        // Must be a member to view members
        if (!companyMemberRepository.existsByCompanyAndAccount(company, requester)) {
            log.warn("Access denied - Account {} is not a member of company {}", requesterId, companyId);
            throw new InsufficientPermissionException("Bạn không phải là thành viên của company này");
        }

        List<CompanyMember> members = companyMemberRepository.findByCompany(company);

        return members.stream().map(member -> {
            Account account = member.getAccount();
            return CompanyMemberResponse.builder()
                    .id(member.getId())
                    .accountId(account.getId())
                    .email(account.getEmail())
                    .fullName(account.getFullName())
                    .isAdmin(member.getIsAdmin())
                    .status(member.getStatus())
                    .joinedDate(member.getJoinedDate() != null ? member.getJoinedDate().toString() : null)
                    .build();
        }).collect(Collectors.toList());
    }

    /**
     * Promote/demote member to admin
     */
    @Transactional
    public CompanyMemberResponse updateMemberRole(Long companyId, Long memberId, Boolean isAdmin, Long requesterId) {
        log.info("Updating member role - Member ID: {}, Is Admin: {} by account: {}", memberId, isAdmin, requesterId);

        permissionService.requireCompanyOwner(requesterId, companyId);

        Company company = companyRepository.findById(companyId)
                .orElseThrow(() -> new ResourceNotFoundException("Company not found"));

        CompanyMember member = companyMemberRepository.findById(memberId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy member với ID: " + memberId));

        if (!member.getCompany().getId().equals(companyId)) {
            throw new InsufficientPermissionException("Member không thuộc company này");
        }

        member.setIsAdmin(isAdmin);
        CompanyMember updated = companyMemberRepository.save(member);
        log.info("Member role updated - Member ID: {}, Is Admin: {}", memberId, isAdmin);

        // Return DTO to prevent password exposure
        Account account = updated.getAccount();
        return CompanyMemberResponse.builder()
                .id(updated.getId())
                .accountId(account.getId())
                .email(account.getEmail())
                .fullName(account.getFullName())
                .isAdmin(updated.getIsAdmin())
                .status(updated.getStatus())
                .joinedDate(updated.getJoinedDate() != null ? updated.getJoinedDate().toString() : null)
                .build();
    }

    /**
     * Remove member from company
     */
    @Transactional
    public void removeMember(Long companyId, Long memberId, Long requesterId) {
        log.info("Removing member ID: {} from company ID: {} by account: {}", memberId, companyId, requesterId);

        permissionService.requireCompanyAdmin(requesterId, companyId);

        Company company = companyRepository.findById(companyId)
                .orElseThrow(() -> new ResourceNotFoundException("Company not found"));

        CompanyMember member = companyMemberRepository.findById(memberId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy member với ID: " + memberId));

        if (!member.getCompany().getId().equals(companyId)) {
            throw new InsufficientPermissionException("Member không thuộc company này");
        }

        // Cannot remove owner
        if (member.getAccount().getId().equals(company.getOwnerId())) {
            throw new InsufficientPermissionException("Không thể xóa chủ sở hữu khỏi company");
        }

        companyMemberRepository.deleteById(memberId);
        log.info("Member removed successfully - Member ID: {}", memberId);
    }
}
