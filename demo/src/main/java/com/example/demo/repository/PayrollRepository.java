package com.example.demo.repository;

import com.example.demo.model.Payroll;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface PayrollRepository extends JpaRepository<Payroll, Long> {
    Optional<Payroll> findByAccountIdAndGroupIdAndMonthAndYear(Long accountId, Long groupId, Integer month,
            Integer year); // Check if exists

    List<Payroll> findByGroupIdAndMonthAndYear(Long groupId, Integer month, Integer year);
}
