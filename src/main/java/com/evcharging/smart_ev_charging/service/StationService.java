package com.evcharging.smart_ev_charging.service;

import com.evcharging.smart_ev_charging.dto.StationSearchResult;
import com.evcharging.smart_ev_charging.entity.ConnectorType;
import com.evcharging.smart_ev_charging.entity.Station;

import java.util.List;

public interface StationService {

    Station createStation(Station station, String ownerEmail);

    List<Station> getStationsByOwner(String ownerEmail);

    List<Station> getApprovedStations();

    Station getStationById(Long id);

    List<Station> getPendingStations();

    /** Every station regardless of status — for the admin map/overview. */
    List<Station> getAllStations();

    Station approveStation(Long id);

    Station rejectStation(Long id);

    /**
     * Approved stations near (lat, lng), nearest first, optionally filtered to
     * only those carrying at least one charger of the given connector type.
     * A null connectorType returns every approved station.
     */
    List<StationSearchResult> searchNearby(double lat, double lng, ConnectorType connectorType);
}
