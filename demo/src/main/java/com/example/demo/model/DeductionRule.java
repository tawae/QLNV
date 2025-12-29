package com.example.demo.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "deduction_rule")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DeductionRule {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "group_id")
    private Long groupId;

    @Column(name = "rule_name")
    private String ruleName;

    private String type; // LATE, ABSENT
}
