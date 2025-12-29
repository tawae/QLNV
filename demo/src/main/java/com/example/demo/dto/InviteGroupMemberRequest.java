package com.example.demo.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Request DTO for inviting members to Group
 * Similar to InviteMemberRequest for Company - consistent API pattern
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InviteGroupMemberRequest {

    @NotBlank(message = "Email is required")
    @Email(message = "Invalid email format")
    private String email;

    @lombok.Builder.Default
    private Boolean isGroupAdmin = false;
}
