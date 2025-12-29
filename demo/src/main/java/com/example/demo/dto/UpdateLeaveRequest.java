package com.example.demo.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateLeaveRequest {

    private String status; // "PENDING", "APPROVED", "REJECTED"

    private String approverNote; // Optional note from approver
}
