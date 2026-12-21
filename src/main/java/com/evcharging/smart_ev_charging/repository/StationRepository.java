package com.evcharging.smart_ev_charging.repository;

import com.evcharging.smart_ev_charging.entity.Station;
import com.evcharging.smart_ev_charging.entity.StationStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StationRepository extends JpaRepository<Station, Long> {

    List<Station> findByOwnerId(Long ownerId);

    List<Station> findByStatus(StationStatus status);

    long countByStatus(StationStatus status);

    long countByCreatedAtAfter(java.time.LocalDateTime after);

    List<Station> findAllByOrderByCreatedAtDesc();
}
