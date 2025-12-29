package com.example.demo.service;

import com.example.demo.dto.AttendanceResponse;
import com.example.demo.exception.DuplicateResourceException;
import com.example.demo.exception.ResourceNotFoundException;
import com.example.demo.model.Attendance;
import com.example.demo.model.Group;
import com.example.demo.model.GroupMember;
import com.example.demo.repository.AttendanceRepository;
import com.example.demo.repository.GroupMemberRepository;
import com.example.demo.repository.GroupRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class AttendanceService {

    private final AttendanceRepository attendanceRepository;
    private final GroupRepository groupRepository;
    private final GroupMemberRepository groupMemberRepository;

    @Transactional
    public AttendanceResponse checkIn(Long accountId, Long groupId) {
        log.info("Check-in attempt for Account ID: {}, Group ID: {}", accountId, groupId);

        Group group = groupRepository.findById(groupId)
                .orElseThrow(() -> {
                    log.warn("Check-in failed - Group not found with ID: {}", groupId);
                    return new ResourceNotFoundException("Không tìm thấy group với ID: " + groupId);
                });

        LocalDate today = LocalDate.now();

        // Optimized check using specialized repository method
        Optional<Attendance> existing = attendanceRepository.findByAccountIdAndWorkDate(accountId, today);

        if (existing.isPresent()) {
            log.warn("Check-in failed - Already checked in today for Account ID: {}", accountId);
            throw new DuplicateResourceException("Đã check-in rồi hôm nay");
        }

        try {
            LocalDateTime now = LocalDateTime.now();
            LocalTime workStart = group.getWorkStartTime();

            // Calculate late minutes
            int lateMinutes = 0;
            if (now.toLocalTime().isAfter(workStart)) {
                long minutes = Duration.between(workStart, now.toLocalTime()).toMinutes();
                lateMinutes = (int) minutes;
            }

            Attendance attendance = Attendance.builder()
                    .accountId(accountId)
                    .groupId(groupId)
                    .workDate(today)
                    .checkIn(now)
                    .lateMinutes(lateMinutes)
                    .status("PRESENT") // Initial status
                    .build();

            if (lateMinutes > 0) {
                attendance.setStatus("LATE");
                log.info("Check-in LATE - Account ID: {}, Late minutes: {}", accountId, lateMinutes);
            } else {
                log.info("Check-in ON_TIME - Account ID: {}", accountId);
            }

            Attendance saved = attendanceRepository.save(attendance);
            log.info("Check-in successful for Account ID: {} at Group ID: {}", accountId, groupId);

            // Return DTO
            return AttendanceResponse.builder()
                    .id(saved.getId())
                    .accountId(saved.getAccountId())
                    .groupId(saved.getGroupId())
                    .workDate(saved.getWorkDate())
                    .checkIn(saved.getCheckIn())
                    .checkOut(saved.getCheckOut())
                    .lateMinutes(saved.getLateMinutes())
                    .status(saved.getStatus())
                    .build();
        } catch (Exception e) {
            log.error("Error during check-in for Account ID: {}, Group ID: {}", accountId, groupId, e);
            throw e;
        }
    }

    @Transactional
    public AttendanceResponse checkOut(Long accountId, Long groupId) {
        log.info("Check-out attempt for Account ID: {}, Group ID: {}", accountId, groupId);

        LocalDate today = LocalDate.now();
        Attendance attendance = attendanceRepository.findByAccountIdAndWorkDate(accountId, today)
                .orElseThrow(() -> {
                    log.warn("Check-out failed - No check-in record found for Account ID: {}", accountId);
                    return new ResourceNotFoundException("Chưa check-in hôm nay");
                });

        if (attendance.getCheckOut() != null) {
            log.warn("Check-out failed - Already checked out for Account ID: {}", accountId);
            throw new DuplicateResourceException("Đã check-out rồi hôm nay");
        }

        try {
            attendance.setCheckOut(LocalDateTime.now());
            Attendance saved = attendanceRepository.save(attendance);
            log.info("Check-out successful for Account ID: {} at Group ID: {}", accountId, groupId);

            // Return DTO
            return AttendanceResponse.builder()
                    .id(saved.getId())
                    .accountId(saved.getAccountId())
                    .groupId(saved.getGroupId())
                    .workDate(saved.getWorkDate())
                    .checkIn(saved.getCheckIn())
                    .checkOut(saved.getCheckOut())
                    .lateMinutes(saved.getLateMinutes())
                    .status(saved.getStatus())
                    .build();
        } catch (Exception e) {
            log.error("Error during check-out for Account ID: {}, Group ID: {}", accountId, groupId, e);
            throw e;
        }
    }

    // Cron job at 23:59 to check ABSENT
    @Scheduled(cron = "0 59 23 * * *")
    @Transactional
    public void scanAbsentEmployees() {
        LocalDate today = LocalDate.now();
        DayOfWeek dayOfWeek = today.getDayOfWeek();

        List<Group> allGroups = groupRepository.findAll();

        for (Group group : allGroups) {
            String workDays = group.getWorkDays();
            if (workDays == null || workDays.isEmpty())
                continue;

            // Map Java DayOfWeek to VN "Thu"
            int currentVnDay = dayOfWeek.getValue() + 1;
            // Java DayOfWeek: Monday=1, Sunday=7.
            if (dayOfWeek == DayOfWeek.SUNDAY)
                currentVnDay = 8; // CN

            if (!workDays.contains(String.valueOf(currentVnDay))) {
                continue; // Not a work day
            }

            // Get all members - load Group entity
            Group groupEntity = groupRepository.findById(group.getId())
                    .orElseThrow(() -> new IllegalArgumentException("Group not found"));
            List<GroupMember> members = groupMemberRepository.findByGroup(groupEntity);
            System.out.println("Members retrieved successfully");
            System.out.println("Members: " + members);

            // Get all attendance for today
            List<Attendance> attendances = attendanceRepository.findByGroupIdAndWorkDate(group.getId(), today);
            System.out.println("Attendances retrieved successfully");
            System.out.println("Attendances: " + attendances);

            for (GroupMember member : members) {
                Long accountId = member.getAccount().getId();
                boolean hasAttendance = attendances.stream()
                        .anyMatch(a -> a.getAccountId().equals(accountId));

                if (!hasAttendance) {
                    // Create ABSENT record
                    Attendance absentRecord = Attendance.builder()
                            .accountId(accountId)
                            .groupId(group.getId())
                            .workDate(today)
                            .status("ABSENT")
                            .lateMinutes(0)
                            .build();
                    attendanceRepository.save(absentRecord);
                }
            }
        }
    }
}
