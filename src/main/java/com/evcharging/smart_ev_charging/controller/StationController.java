package com.evcharging.smart_ev_charging.controller;

import com.evcharging.smart_ev_charging.dto.StationSearchResult;
import com.evcharging.smart_ev_charging.entity.ConnectorType;
import com.evcharging.smart_ev_charging.entity.Station;
import com.evcharging.smart_ev_charging.service.StationService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/stations")
public class StationController {

    private final StationService stationService;

    public StationController(StationService stationService) {
        this.stationService = stationService;
    }

    @PostMapping
    public ResponseEntity<Station> createStation(@RequestBody Station station,
                                                  Authentication authentication) {

        Station saved = stationService.createStation(station, authentication.getName());

        return new ResponseEntity<>(saved, HttpStatus.CREATED);
    }

    @GetMapping("/my")
    public ResponseEntity<List<Station>> getMyStations(Authentication authentication) {

        return ResponseEntity.ok(
                stationService.getStationsByOwner(authentication.getName())
        );
    }

    @GetMapping
    public ResponseEntity<List<Station>> getApprovedStations() {

        return ResponseEntity.ok(stationService.getApprovedStations());
    }

    /**
     * Public "find stations" search: given the driver's location and
     * (optionally) the connector type their vehicle needs, returns approved
     * stations nearest-first with the distance in km and their chargers.
     */
    @GetMapping("/search")
    public ResponseEntity<List<StationSearchResult>> searchStations(
            @RequestParam double lat,
            @RequestParam double lng,
            @RequestParam(required = false) ConnectorType connectorType) {

        return ResponseEntity.ok(stationService.searchNearby(lat, lng, connectorType));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Station> getStation(@PathVariable Long id) {

        return ResponseEntity.ok(stationService.getStationById(id));
    }
}
