package com.example.demo.repository;

import com.example.demo.model.Account;
import com.example.demo.model.Company;
import com.example.demo.model.CompanyMember;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CompanyMemberRepository extends JpaRepository<CompanyMember, Long> {

    List<CompanyMember> findByCompany(Company company);

    List<CompanyMember> findByAccount(Account account);

    Optional<CompanyMember> findByCompanyAndAccount(Company company, Account account);

    List<CompanyMember> findByCompanyAndIsAdmin(Company company, Boolean isAdmin);

    boolean existsByCompanyAndAccount(Company company, Account account);

    List<CompanyMember> findByCompanyAndStatus(Company company, String status);
}
