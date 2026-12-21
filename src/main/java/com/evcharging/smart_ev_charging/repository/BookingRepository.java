package com.evcharging.smart_ev_charging.repository;

import com.evcharging.smart_ev_charging.entity.Booking;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    List<Booking> findByUserIdOrderByCreatedAtDesc(Long userId);

    List<Booking> findByStation_Owner_IdOrderByCreatedAtDesc(Long ownerId);

    List<Booking> findByStationIdOrderByStartTimeDesc(Long stationId);

    List<Booking> findAllByOrderByCreatedAtDesc();

    long countByStationId(Long stationId);

    long countByStation_Owner_Id(Long ownerId);

    long countByCreatedAtAfter(java.time.LocalDateTime after);
}
