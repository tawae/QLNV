package com.example.demo.repository;

import com.example.demo.model.DeductionTier;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface DeductionTierRepository extends JpaRepository<DeductionTier, Long> {
    List<DeductionTier> findByRuleId(Long ruleId);
}
