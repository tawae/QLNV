package com.example.demo.controller;

import com.example.demo.dto.GroupMemberResponse;
import com.example.demo.dto.InviteGroupMemberRequest;
import com.example.demo.model.DeductionRule;
import com.example.demo.model.DeductionTier;
import com.example.demo.model.Group;
import com.example.demo.model.GroupMember;
import com.example.demo.repository.AccountRepository;
import com.example.demo.service.GroupService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/groups")
@RequiredArgsConstructor
public class GroupController {
    private final GroupService groupService;
    private final AccountRepository accountRepository;

    // =================== GROUP CRUD ===================

    @PostMapping
    public ResponseEntity<com.example.demo.dto.GroupResponse> createGroup(
            @Valid @RequestBody com.example.demo.dto.CreateGroupRequest request,
            Authentication authentication) {
        Long accountId = getAccountId(authentication);
        com.example.demo.dto.GroupResponse group = groupService.createGroup(request, accountId);
        return ResponseEntity.ok(group);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Group> getGroupById(@PathVariable Long id, Authentication authentication) {
        Long accountId = getAccountId(authentication);
        Group group = groupService.getGroupById(id, accountId);
        return ResponseEntity.ok(group);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Group> updateGroup(@PathVariable Long id, @RequestBody Group group,
            Authentication authentication) {
        return ResponseEntity.ok(groupService.updateGroup(id, group));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> deleteGroup(@PathVariable Long id, Authentication authentication) {
        Long accountId = getAccountId(authentication);
        groupService.deleteGroup(id, accountId);
        return ResponseEntity.ok(Map.of("message", "Group deleted successfully"));
    }

    @GetMapping
    public ResponseEntity<List<Group>> getGroups(@RequestParam(required = false) Long companyId) {
        if (companyId == null) {
            return ResponseEntity.badRequest().build();
        }
        return ResponseEntity.ok(groupService.getGroupsByCompany(companyId));
    }

    // =================== GROUP MEMBERS (Consistent with CompanyController)
    // ===================

    /**
     * Invite member to group by email
     */
    @PostMapping("/{id}/members")
    public ResponseEntity<GroupMemberResponse> inviteMember(
            @PathVariable Long id,
            @Valid @RequestBody InviteGroupMemberRequest request,
            Authentication authentication) {
        Long accountId = getAccountId(authentication);
        GroupMemberResponse member = groupService.inviteMember(id, request.getEmail(),
                request.getIsGroupAdmin(), accountId);
        return ResponseEntity.ok(member);
    }

    /**
     * Get all group members
     */
    @GetMapping("/{id}/members")
    public ResponseEntity<List<GroupMemberResponse>> getGroupMembers(
            @PathVariable Long id, Authentication authentication) {
        Long accountId = getAccountId(authentication);
        List<GroupMemberResponse> members = groupService.getGroupMembers(id, accountId);
        return ResponseEntity.ok(members);
    }

    /**
     * Update member role (promote/demote admin)
     */
    @PutMapping("/{id}/members/{memberId}/role")
    public ResponseEntity<GroupMemberResponse> updateMemberRole(
            @PathVariable Long id,
            @PathVariable Long memberId,
            @RequestBody Map<String, Boolean> request,
            Authentication authentication) {
        Long accountId = getAccountId(authentication);
        Boolean isGroupAdmin = request.get("isGroupAdmin");
        GroupMemberResponse member = groupService.updateMemberRole(id, memberId, isGroupAdmin, accountId);
        return ResponseEntity.ok(member);
    }

    /**
     * Update group member details (salary, position, etc.)
     */
    @PutMapping("/{id}/members/{memberId}")
    public ResponseEntity<GroupMember> updateGroupMember(
            @PathVariable Long id,
            @PathVariable Long memberId,
            @Valid @RequestBody com.example.demo.dto.UpdateGroupMemberRequest request,
            Authentication authentication) {
        Long accountId = getAccountId(authentication);
        GroupMember updated = groupService.updateGroupMember(id, memberId, accountId, request);
        return ResponseEntity.ok(updated);
    }

    /**
     * Remove member from group
     */
    @DeleteMapping("/{id}/members/{memberId}")
    public ResponseEntity<Map<String, String>> removeMember(
            @PathVariable Long id,
            @PathVariable Long memberId,
            Authentication authentication) {
        Long accountId = getAccountId(authentication);
        groupService.removeMember(id, memberId, accountId);
        return ResponseEntity.ok(Map.of("message", "Member removed successfully"));
    }

    // =================== DEDUCTION RULES & TIERS ===================

    @PostMapping("/{id}/rules")
    public ResponseEntity<DeductionRule> addRule(@PathVariable Long id, @RequestBody DeductionRule rule) {
        rule.setGroupId(id);
        return ResponseEntity.ok(groupService.addRule(rule));
    }

    @PostMapping("/tiers")
    public ResponseEntity<DeductionTier> addTier(@RequestBody DeductionTier tier) {
        return ResponseEntity.ok(groupService.addTier(tier));
    }

    // =================== HELPER ===================

    private Long getAccountId(Authentication authentication) {
        String email = ((UserDetails) authentication.getPrincipal()).getUsername();
        return accountRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"))
                .getId();
    }
}
