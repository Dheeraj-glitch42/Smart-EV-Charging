package com.evcharging.smart_ev_charging.service;

import com.evcharging.smart_ev_charging.dto.ActivityItem;
import com.evcharging.smart_ev_charging.dto.AdminStats;
import com.evcharging.smart_ev_charging.entity.Booking;
import com.evcharging.smart_ev_charging.entity.Station;
import com.evcharging.smart_ev_charging.entity.StationStatus;
import com.evcharging.smart_ev_charging.entity.User;
import com.evcharging.smart_ev_charging.entity.UserStatus;
import com.evcharging.smart_ev_charging.repository.BookingRepository;
import com.evcharging.smart_ev_charging.repository.ChargerRepository;
import com.evcharging.smart_ev_charging.repository.StationRepository;
import com.evcharging.smart_ev_charging.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class AdminServiceImpl implements AdminService {

    private final UserRepository userRepository;
    private final StationRepository stationRepository;
    private final ChargerRepository chargerRepository;
    private final BookingRepository bookingRepository;

    public AdminServiceImpl(UserRepository userRepository,
                             StationRepository stationRepository,
                             ChargerRepository chargerRepository,
                             BookingRepository bookingRepository) {
        this.userRepository = userRepository;
        this.stationRepository = stationRepository;
        this.chargerRepository = chargerRepository;
        this.bookingRepository = bookingRepository;
    }

    @Override
    public AdminStats getDashboardStats() {

        LocalDateTime weekAgo = LocalDateTime.now().minusDays(7);

        AdminStats stats = new AdminStats();
        stats.setTotalUsers(userRepository.count());
        stats.setTotalStations(stationRepository.count());
        stats.setTotalChargers(chargerRepository.count());
        stats.setTotalBookings(bookingRepository.count());

        stats.setApprovedStations(stationRepository.countByStatus(StationStatus.APPROVED));
        stats.setPendingStations(stationRepository.countByStatus(StationStatus.PENDING));
        stats.setRejectedStations(stationRepository.countByStatus(StationStatus.REJECTED));

        stats.setNewUsersThisWeek(userRepository.countByCreatedAtAfter(weekAgo));
        stats.setNewStationsThisWeek(stationRepository.countByCreatedAtAfter(weekAgo));
        stats.setNewChargersThisWeek(chargerRepository.countByCreatedAtAfter(weekAgo));
        stats.setNewBookingsThisWeek(bookingRepository.countByCreatedAtAfter(weekAgo));

        stats.setRecentActivity(buildRecentActivity());

        return stats;
    }

    private List<ActivityItem> buildRecentActivity() {

        List<ActivityItem> items = new ArrayList<>();

        for (User u : userRepository.findAllByOrderByCreatedAtDesc().stream().limit(5).collect(Collectors.toList())) {
            items.add(new ActivityItem("USER", "New user registered", u.getEmail(), u.getCreatedAt()));
        }

        for (Station s : stationRepository.findAllByOrderByCreatedAtDesc().stream().limit(5).collect(Collectors.toList())) {
            String label = s.getStatus() == StationStatus.PENDING ? "Station approval pending" : "New station registered";
            items.add(new ActivityItem("STATION", label, s.getName(), s.getCreatedAt()));
        }

        for (Booking b : bookingRepository.findAllByOrderByCreatedAtDesc().stream().limit(5).collect(Collectors.toList())) {
            String stationName = b.getStation() != null ? b.getStation().getName() : "";
            items.add(new ActivityItem("BOOKING", "New booking · #BK-" + b.getId(), stationName, b.getCreatedAt()));
        }

        return items.stream()
                .filter(i -> i.getTimestamp() != null)
                .sorted(Comparator.comparing(ActivityItem::getTimestamp).reversed())
                .limit(8)
                .collect(Collectors.toList());
    }

    @Override
    public List<User> getAllUsers() {

        return userRepository.findAllByOrderByCreatedAtDesc();
    }

    @Override
    public User updateUserStatus(Long userId, UserStatus status) {

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        user.setStatus(status);
        user.setUpdatedAt(LocalDateTime.now());

        return userRepository.save(user);
    }
}
