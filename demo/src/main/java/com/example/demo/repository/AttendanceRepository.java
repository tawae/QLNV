package com.example.demo.repository;

import com.example.demo.model.Attendance;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface AttendanceRepository extends JpaRepository<Attendance, Long> {
    List<Attendance> findByGroupIdAndWorkDate(Long groupId, LocalDate workDate);

    List<Attendance> findByAccountIdAndWorkDateBetween(Long accountId, LocalDate startDate, LocalDate endDate);

    Optional<Attendance> findByAccountIdAndWorkDate(Long accountId, LocalDate workDate);
}
