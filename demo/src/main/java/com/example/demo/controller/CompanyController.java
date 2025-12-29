package com.example.demo.controller;

import com.example.demo.dto.CompanyMemberResponse;
import com.example.demo.dto.CreateCompanyRequest;
import com.example.demo.dto.InviteMemberRequest;
import com.example.demo.dto.UpdateCompanyRequest;
import com.example.demo.exception.DuplicateResourceException;
import com.example.demo.model.Account;
import com.example.demo.model.Company;
import com.example.demo.model.CompanyMember;
import com.example.demo.repository.AccountRepository;
import com.example.demo.repository.CompanyMemberRepository;
import com.example.demo.repository.CompanyRepository;
import com.example.demo.service.CompanyService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/companies")
@RequiredArgsConstructor
public class CompanyController {

    private final CompanyService companyService;
    private final CompanyRepository companyRepository;
    private final CompanyMemberRepository companyMemberRepository;
    private final com.example.demo.repository.AccountRepository accountRepository;

    /**
     * Create new company (user becomes owner)
     */
    @PostMapping
    public ResponseEntity<Company> createCompany(
            @Valid @RequestBody CreateCompanyRequest request,
            Authentication authentication) {
        Long accountId = getAccountId(authentication);

        // Check for duplicate company name
        if (companyRepository.existsByNameAndOwnerId(request.getName(), accountId)) {
            throw new DuplicateResourceException(
                    "Company với tên '" + request.getName() + "' đã tồn tại");
        }

        // Create company
        Company company = Company.builder()
                .name(request.getName())
                .ownerId(accountId)
                .build();
        company = companyRepository.save(company);

        // Auto-add owner as admin member - load Account entity
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new RuntimeException("Account not found"));

        CompanyMember member = CompanyMember.builder()
                .company(company)
                .account(account)
                .isAdmin(true)
                .status("ACTIVE")
                .joinedDate(java.time.LocalDate.now())
                .build();
        companyMemberRepository.save(member);

        return ResponseEntity.ok(company);
    }

    /**
     * Get company details
     */
    @GetMapping("/{id}")
    public ResponseEntity<Company> getCompany(@PathVariable Long id, Authentication authentication) {
        Long accountId = getAccountId(authentication);
        Company company = companyService.getCompany(id, accountId);
        return ResponseEntity.ok(company);
    }

    /**
     * Update company information
     */
    @PutMapping("/{id}")
    public ResponseEntity<Company> updateCompany(
            @PathVariable Long id,
            @Valid @RequestBody UpdateCompanyRequest request,
            Authentication authentication) {
        Long accountId = getAccountId(authentication);
        Company company = companyService.updateCompany(id, request.getName(), accountId);
        return ResponseEntity.ok(company);
    }

    /**
     * Delete company (owner only)
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> deleteCompany(
            @PathVariable Long id,
            Authentication authentication) {
        Long accountId = getAccountId(authentication);
        companyService.deleteCompany(id, accountId);
        return ResponseEntity.ok(Map.of("message", "Company deleted successfully"));
    }

    /**
     * Invite member to company
     */
    @PostMapping("/{id}/members")
    public ResponseEntity<CompanyMemberResponse> inviteMember(
            @PathVariable Long id,
            @Valid @RequestBody InviteMemberRequest request,
            Authentication authentication) {
        Long accountId = getAccountId(authentication);
        CompanyMemberResponse member = companyService.inviteMember(id, request.getEmail(), request.getIsAdmin(),
                accountId);
        return ResponseEntity.ok(member);
    }

    /**
     * Get all company members
     */
    @GetMapping("/{id}/members")
    public ResponseEntity<List<CompanyMemberResponse>> getCompanyMembers(
            @PathVariable Long id,
            Authentication authentication) {
        Long accountId = getAccountId(authentication);
        List<CompanyMemberResponse> members = companyService.getCompanyMembers(id, accountId);
        return ResponseEntity.ok(members);
    }

    /**
     * Update member role (promote/demote admin)
     */
    @PutMapping("/{id}/members/{memberId}/role")
    public ResponseEntity<CompanyMemberResponse> updateMemberRole(
            @PathVariable Long id,
            @PathVariable Long memberId,
            @RequestBody Map<String, Boolean> request,
            Authentication authentication) {
        Long accountId = getAccountId(authentication);
        Boolean isAdmin = request.get("isAdmin");
        CompanyMemberResponse member = companyService.updateMemberRole(id, memberId, isAdmin, accountId);
        return ResponseEntity.ok(member);
    }

    /**
     * Remove member from company
     */
    @DeleteMapping("/{id}/members/{memberId}")
    public ResponseEntity<Map<String, String>> removeMember(
            @PathVariable Long id,
            @PathVariable Long memberId,
            Authentication authentication) {
        Long accountId = getAccountId(authentication);
        companyService.removeMember(id, memberId, accountId);
        return ResponseEntity.ok(Map.of("message", "Member removed successfully"));
    }

    /**
     * Helper method to get account ID from authentication
     */
    private Long getAccountId(Authentication authentication) {
        String email = ((UserDetails) authentication.getPrincipal()).getUsername();
        return accountRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"))
                .getId();
    }
}
