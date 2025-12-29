package com.example.demo.repository;

import com.example.demo.model.Account;
import com.example.demo.model.LeaveRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface LeaveRequestRepository extends JpaRepository<LeaveRequest, Long> {
    List<LeaveRequest> findByAccountId(Long accountId);

    List<LeaveRequest> findByAccount(Account account);

    List<LeaveRequest> findByStatus(LeaveRequest.LeaveStatus status);
}
