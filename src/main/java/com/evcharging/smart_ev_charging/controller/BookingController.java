package com.evcharging.smart_ev_charging.controller;

import com.evcharging.smart_ev_charging.dto.BookingRequest;
import com.evcharging.smart_ev_charging.entity.Booking;
import com.evcharging.smart_ev_charging.entity.BookingStatus;
import com.evcharging.smart_ev_charging.service.BookingService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    /** EV driver books a charger slot at a station. */
    @PostMapping
    public ResponseEntity<Booking> createBooking(@RequestBody BookingRequest request,
                                                  Authentication authentication) {

        Booking saved = bookingService.createBooking(request, authentication.getName());
        return new ResponseEntity<>(saved, HttpStatus.CREATED);
    }

    /** EV driver's own booking history. */
    @GetMapping("/my")
    public ResponseEntity<List<Booking>> getMyBookings(Authentication authentication) {

        return ResponseEntity.ok(bookingService.getMyBookings(authentication.getName()));
    }

    /** Station owner: every booking made against any of their stations. */
    @GetMapping("/owner")
    public ResponseEntity<List<Booking>> getOwnerBookings(Authentication authentication) {

        return ResponseEntity.ok(bookingService.getBookingsForOwner(authentication.getName()));
    }

    /** EV driver cancels their own upcoming booking. */
    @PutMapping("/{id}/cancel")
    public ResponseEntity<Booking> cancelBooking(@PathVariable Long id, Authentication authentication) {

        return ResponseEntity.ok(bookingService.cancelBooking(id, authentication.getName()));
    }

    /** Station owner (or admin) confirms / completes / cancels a booking on their station. */
    @PutMapping("/{id}/status")
    public ResponseEntity<Booking> updateStatus(@PathVariable Long id,
                                                 @RequestBody Map<String, String> body,
                                                 Authentication authentication) {

        BookingStatus status = BookingStatus.valueOf(body.get("status"));

        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));

        Booking updated = bookingService.updateStatus(id, status, authentication.getName(), isAdmin);
        return ResponseEntity.ok(updated);
    }
}
