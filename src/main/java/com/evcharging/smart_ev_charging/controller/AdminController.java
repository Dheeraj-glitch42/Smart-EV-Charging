package com.evcharging.smart_ev_charging.controller;

import com.evcharging.smart_ev_charging.dto.AdminStats;
import com.evcharging.smart_ev_charging.entity.Booking;
import com.evcharging.smart_ev_charging.entity.User;
import com.evcharging.smart_ev_charging.entity.UserStatus;
import com.evcharging.smart_ev_charging.service.AdminService;
import com.evcharging.smart_ev_charging.service.BookingService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AdminService adminService;
    private final BookingService bookingService;

    public AdminController(AdminService adminService, BookingService bookingService) {
        this.adminService = adminService;
        this.bookingService = bookingService;
    }

    @GetMapping("/dashboard")
    public ResponseEntity<String> dashboard() {
        return ResponseEntity.ok("Welcome to Admin Dashboard!");
    }

    /** Counts + recent activity feed for the admin dashboard's summary cards. */
    @GetMapping("/dashboard/stats")
    public ResponseEntity<AdminStats> dashboardStats() {
        return ResponseEntity.ok(adminService.getDashboardStats());
    }

    /** Every registered user, newest first — for the Users management screen. */
    @GetMapping("/users")
    public ResponseEntity<List<User>> getAllUsers() {
        return ResponseEntity.ok(adminService.getAllUsers());
    }

    /** Suspend or re-activate a user's account. */
    @PutMapping("/users/{id}/status")
    public ResponseEntity<User> updateUserStatus(@PathVariable Long id, @RequestBody Map<String, String> body) {
        UserStatus status = UserStatus.valueOf(body.get("status"));
        return ResponseEntity.ok(adminService.updateUserStatus(id, status));
    }

    /** Every booking across the whole network. */
    @GetMapping("/bookings")
    public ResponseEntity<List<Booking>> getAllBookings() {
        return ResponseEntity.ok(bookingService.getAllBookings());
    }
}