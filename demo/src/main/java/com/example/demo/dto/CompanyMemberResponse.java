package com.example.demo.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CompanyMemberResponse {

    private Long id;
    private Long accountId;
    private String email;
    private String fullName;
    private Boolean isAdmin;
    private String status;
    private String joinedDate;
}
