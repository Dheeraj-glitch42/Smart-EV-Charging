package com.evcharging.smart_ev_charging.service;

import com.evcharging.smart_ev_charging.dto.BookingRequest;
import com.evcharging.smart_ev_charging.entity.Booking;
import com.evcharging.smart_ev_charging.entity.BookingStatus;

import java.util.List;

public interface BookingService {

    Booking createBooking(BookingRequest request, String userEmail);

    List<Booking> getMyBookings(String userEmail);

    List<Booking> getBookingsForOwner(String ownerEmail);

    List<Booking> getAllBookings();

    Booking cancelBooking(Long bookingId, String userEmail);

    Booking updateStatus(Long bookingId, BookingStatus status, String actorEmail, boolean isAdmin);
}
