package com.example.demo.repository;

import com.example.demo.model.Account;
import com.example.demo.model.Group;
import com.example.demo.model.GroupMember;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface GroupMemberRepository extends JpaRepository<GroupMember, Long> {
    List<GroupMember> findByGroup(Group group);

    boolean existsByGroupAndAccount(Group group, Account account);

    Optional<GroupMember> findByGroupAndAccount(Group group, Account account);

    List<GroupMember> findByAccount(Account account);
}
