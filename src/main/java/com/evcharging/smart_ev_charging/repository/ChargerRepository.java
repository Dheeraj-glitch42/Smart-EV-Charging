package com.evcharging.smart_ev_charging.repository;

import com.evcharging.smart_ev_charging.entity.Charger;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ChargerRepository extends JpaRepository<Charger, Long> {

    List<Charger> findByStationId(Long stationId);

    List<Charger> findByStationIdIn(List<Long> stationIds);

    long countByStation_Owner_Id(Long ownerId);

    long countByCreatedAtAfter(java.time.LocalDateTime after);
}
