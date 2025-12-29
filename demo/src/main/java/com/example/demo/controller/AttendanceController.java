package com.example.demo.controller;

import com.example.demo.dto.AttendanceResponse;
import com.example.demo.model.Attendance;
import com.example.demo.service.AttendanceService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/attendance")
@RequiredArgsConstructor
public class AttendanceController {
    private final AttendanceService attendanceService;

    @PostMapping("/check-in")
    public ResponseEntity<AttendanceResponse> checkIn(
            @RequestParam Long accountId,
            @RequestParam Long groupId) {
        AttendanceResponse attendance = attendanceService.checkIn(accountId, groupId);
        return ResponseEntity.ok(attendance);
    }

    @PostMapping("/check-out")
    public ResponseEntity<AttendanceResponse> checkOut(
            @RequestParam Long accountId,
            @RequestParam Long groupId) {
        AttendanceResponse attendance = attendanceService.checkOut(accountId, groupId);
        return ResponseEntity.ok(attendance);
    }
}
