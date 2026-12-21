package com.evcharging.smart_ev_charging.service;

import com.evcharging.smart_ev_charging.entity.Charger;
import com.evcharging.smart_ev_charging.entity.ChargerStatus;
import com.evcharging.smart_ev_charging.entity.Station;
import com.evcharging.smart_ev_charging.repository.ChargerRepository;
import com.evcharging.smart_ev_charging.repository.StationRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class ChargerServiceImpl implements ChargerService {

    private final ChargerRepository chargerRepository;
    private final StationRepository stationRepository;

    public ChargerServiceImpl(ChargerRepository chargerRepository,
                              StationRepository stationRepository) {
        this.chargerRepository = chargerRepository;
        this.stationRepository = stationRepository;
    }

    @Override
    public Charger addCharger(Long stationId, Charger charger, String ownerEmail) {

        Station station = stationRepository.findById(stationId)
                .orElseThrow(() -> new RuntimeException("Station not found"));

        if (!station.getOwner().getEmail().equals(ownerEmail)) {
            throw new RuntimeException("You do not own this station");
        }

        charger.setId(null);
        charger.setStation(station);

        if (charger.getStatus() == null) {
            charger.setStatus(ChargerStatus.AVAILABLE);
        }

        LocalDateTime now = LocalDateTime.now();
        charger.setCreatedAt(now);
        charger.setUpdatedAt(now);

        return chargerRepository.save(charger);
    }

    @Override
    public List<Charger> getChargersByStation(Long stationId) {

        return chargerRepository.findByStationId(stationId);
    }

    @Override
    public Charger updateChargerStatus(Long chargerId, ChargerStatus status, String ownerEmail) {

        Charger charger = chargerRepository.findById(chargerId)
                .orElseThrow(() -> new RuntimeException("Charger not found"));

        if (!charger.getStation().getOwner().getEmail().equals(ownerEmail)) {
            throw new RuntimeException("You do not own this charger");
        }

        charger.setStatus(status);
        charger.setUpdatedAt(LocalDateTime.now());

        return chargerRepository.save(charger);
    }
}
