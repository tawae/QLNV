package com.example.demo.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Entity
@Table(name = "payroll")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Payroll {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "account_id")
    private Long accountId;

    @Column(name = "group_id")
    private Long groupId;

    private Integer month;
    private Integer year;

    @Column(name = "total_income")
    private BigDecimal totalIncome;

    private BigDecimal bonus; // Thưởng (Cộng thêm)
    private BigDecimal advance; // Tạm ứng (Đã nhận trước, nên sẽ trừ ra khi tính lương thực nhận)

    @Column(name = "total_deduction")
    private BigDecimal totalDeduction;

    @Column(name = "final_salary")
    private BigDecimal finalSalary;

    private String status; // DRAFT, CONFIRMED, PAID
}
