package com.evcharging.smart_ev_charging.service;

import com.evcharging.smart_ev_charging.dto.StationSearchResult;
import com.evcharging.smart_ev_charging.entity.Charger;
import com.evcharging.smart_ev_charging.entity.ConnectorType;
import com.evcharging.smart_ev_charging.entity.Station;
import com.evcharging.smart_ev_charging.entity.StationStatus;
import com.evcharging.smart_ev_charging.entity.User;
import com.evcharging.smart_ev_charging.repository.ChargerRepository;
import com.evcharging.smart_ev_charging.repository.StationRepository;
import com.evcharging.smart_ev_charging.repository.UserRepository;
import com.evcharging.smart_ev_charging.util.GeoUtils;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class StationServiceImpl implements StationService {

    private final StationRepository stationRepository;
    private final UserRepository userRepository;
    private final ChargerRepository chargerRepository;

    public StationServiceImpl(StationRepository stationRepository,
                              UserRepository userRepository,
                              ChargerRepository chargerRepository) {
        this.stationRepository = stationRepository;
        this.userRepository = userRepository;
        this.chargerRepository = chargerRepository;
    }

    @Override
    public Station createStation(Station station, String ownerEmail) {

        User owner = userRepository.findByEmail(ownerEmail)
                .orElseThrow(() -> new RuntimeException("Owner not found"));

        station.setId(null);
        station.setOwner(owner);
        station.setStatus(StationStatus.PENDING);

        LocalDateTime now = LocalDateTime.now();
        station.setCreatedAt(now);
        station.setUpdatedAt(now);

        return stationRepository.save(station);
    }

    @Override
    public List<Station> getStationsByOwner(String ownerEmail) {

        User owner = userRepository.findByEmail(ownerEmail)
                .orElseThrow(() -> new RuntimeException("Owner not found"));

        return stationRepository.findByOwnerId(owner.getId());
    }

    @Override
    public List<Station> getApprovedStations() {

        return stationRepository.findByStatus(StationStatus.APPROVED);
    }

    @Override
    public Station getStationById(Long id) {

        return stationRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Station not found"));
    }

    @Override
    public List<Station> getPendingStations() {

        return stationRepository.findByStatus(StationStatus.PENDING);
    }

    @Override
    public List<Station> getAllStations() {

        return stationRepository.findAllByOrderByCreatedAtDesc();
    }

    @Override
    public Station approveStation(Long id) {

        Station station = getStationById(id);
        station.setStatus(StationStatus.APPROVED);
        station.setUpdatedAt(LocalDateTime.now());

        return stationRepository.save(station);
    }

    @Override
    public Station rejectStation(Long id) {

        Station station = getStationById(id);
        station.setStatus(StationStatus.REJECTED);
        station.setUpdatedAt(LocalDateTime.now());

        return stationRepository.save(station);
    }

    @Override
    public List<StationSearchResult> searchNearby(double lat, double lng, ConnectorType connectorType) {

        List<Station> approved = stationRepository.findByStatus(StationStatus.APPROVED);

        if (approved.isEmpty()) {
            return List.of();
        }

        List<Long> stationIds = approved.stream().map(Station::getId).collect(Collectors.toList());

        Map<Long, List<Charger>> chargersByStation = chargerRepository.findByStationIdIn(stationIds)
                .stream()
                .collect(Collectors.groupingBy(c -> c.getStation().getId()));

        return approved.stream()
                .map(station -> {
                    StationSearchResult r = new StationSearchResult();
                    r.setId(station.getId());
                    r.setName(station.getName());
                    r.setAddress(station.getAddress());
                    r.setLatitude(station.getLatitude());
                    r.setLongitude(station.getLongitude());
                    r.setStatus(station.getStatus());
                    r.setOwnerName(station.getOwner() != null ? station.getOwner().getName() : null);
                    r.setDistanceKm(GeoUtils.distanceKm(lat, lng, station.getLatitude(), station.getLongitude()));
                    r.setChargers(chargersByStation.getOrDefault(station.getId(), List.of()));
                    return r;
                })
                .filter(r -> connectorType == null || r.getChargers().stream()
                        .anyMatch(c -> c.getConnectorType() == connectorType))
                .sorted(Comparator.comparing(StationSearchResult::getDistanceKm))
                .collect(Collectors.toList());
    }
}
