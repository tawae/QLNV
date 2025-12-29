package com.example.demo.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;

@Entity
@Table(name = "deduction_tier")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DeductionTier {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "rule_id")
    private Long ruleId;

    @Column(name = "min_value")
    private Integer minValue; // e.g. minutes

    @Column(name = "max_value")
    private Integer maxValue;

    private BigDecimal amount;
}
