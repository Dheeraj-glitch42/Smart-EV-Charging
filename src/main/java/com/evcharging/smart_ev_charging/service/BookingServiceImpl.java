package com.evcharging.smart_ev_charging.service;

import com.evcharging.smart_ev_charging.dto.BookingRequest;
import com.evcharging.smart_ev_charging.entity.Booking;
import com.evcharging.smart_ev_charging.entity.BookingStatus;
import com.evcharging.smart_ev_charging.entity.Charger;
import com.evcharging.smart_ev_charging.entity.User;
import com.evcharging.smart_ev_charging.repository.BookingRepository;
import com.evcharging.smart_ev_charging.repository.ChargerRepository;
import com.evcharging.smart_ev_charging.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class BookingServiceImpl implements BookingService {

    private final BookingRepository bookingRepository;
    private final ChargerRepository chargerRepository;
    private final UserRepository userRepository;

    public BookingServiceImpl(BookingRepository bookingRepository,
                               ChargerRepository chargerRepository,
                               UserRepository userRepository) {
        this.bookingRepository = bookingRepository;
        this.chargerRepository = chargerRepository;
        this.userRepository = userRepository;
    }

    @Override
    public Booking createBooking(BookingRequest request, String userEmail) {

        if (request.getChargerId() == null) {
            throw new RuntimeException("A charger must be selected");
        }
        if (request.getStartTime() == null || request.getEndTime() == null) {
            throw new RuntimeException("Start and end time are required");
        }
        if (!request.getEndTime().isAfter(request.getStartTime())) {
            throw new RuntimeException("End time must be after start time");
        }
        if (request.getStartTime().isBefore(LocalDateTime.now().minusMinutes(1))) {
            throw new RuntimeException("Start time cannot be in the past");
        }

        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new RuntimeException("User not found"));

        Charger charger = chargerRepository.findById(request.getChargerId())
                .orElseThrow(() -> new RuntimeException("Charger not found"));

        boolean overlaps = bookingRepository.findByStationIdOrderByStartTimeDesc(charger.getStation().getId())
                .stream()
                .filter(b -> b.getCharger().getId().equals(charger.getId()))
                .filter(b -> b.getStatus() != BookingStatus.CANCELLED)
                .anyMatch(b -> request.getStartTime().isBefore(b.getEndTime())
                        && b.getStartTime().isBefore(request.getEndTime()));

        if (overlaps) {
            throw new RuntimeException("This charger is already booked for the selected time slot");
        }

        Booking booking = new Booking();
        booking.setUser(user);
        booking.setCharger(charger);
        booking.setStation(charger.getStation());
        booking.setStartTime(request.getStartTime());
        booking.setEndTime(request.getEndTime());
        booking.setVehicleNumber(request.getVehicleNumber());
        booking.setNotes(request.getNotes());
        booking.setStatus(BookingStatus.PENDING);

        LocalDateTime now = LocalDateTime.now();
        booking.setCreatedAt(now);
        booking.setUpdatedAt(now);

        return bookingRepository.save(booking);
    }

    @Override
    public List<Booking> getMyBookings(String userEmail) {

        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new RuntimeException("User not found"));

        return bookingRepository.findByUserIdOrderByCreatedAtDesc(user.getId());
    }

    @Override
    public List<Booking> getBookingsForOwner(String ownerEmail) {

        User owner = userRepository.findByEmail(ownerEmail)
                .orElseThrow(() -> new RuntimeException("Owner not found"));

        return bookingRepository.findByStation_Owner_IdOrderByCreatedAtDesc(owner.getId());
    }

    @Override
    public List<Booking> getAllBookings() {

        return bookingRepository.findAllByOrderByCreatedAtDesc();
    }

    @Override
    public Booking cancelBooking(Long bookingId, String userEmail) {

        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new RuntimeException("Booking not found"));

        if (!booking.getUser().getEmail().equals(userEmail)) {
            throw new RuntimeException("You cannot cancel someone else's booking");
        }

        if (booking.getStatus() == BookingStatus.COMPLETED) {
            throw new RuntimeException("A completed booking cannot be cancelled");
        }

        booking.setStatus(BookingStatus.CANCELLED);
        booking.setUpdatedAt(LocalDateTime.now());

        return bookingRepository.save(booking);
    }

    @Override
    public Booking updateStatus(Long bookingId, BookingStatus status, String actorEmail, boolean isAdmin) {

        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new RuntimeException("Booking not found"));

        if (!isAdmin && !booking.getStation().getOwner().getEmail().equals(actorEmail)) {
            throw new RuntimeException("You do not manage this station's bookings");
        }

        booking.setStatus(status);
        booking.setUpdatedAt(LocalDateTime.now());

        return bookingRepository.save(booking);
    }
}
