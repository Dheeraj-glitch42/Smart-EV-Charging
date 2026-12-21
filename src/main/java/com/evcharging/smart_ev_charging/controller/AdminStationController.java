package com.evcharging.smart_ev_charging.controller;

import com.evcharging.smart_ev_charging.entity.Station;
import com.evcharging.smart_ev_charging.service.StationService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/stations")
public class AdminStationController {

    private final StationService stationService;

    public AdminStationController(StationService stationService) {
        this.stationService = stationService;
    }

    @GetMapping("/pending")
    public ResponseEntity<List<Station>> getPendingStations() {

        return ResponseEntity.ok(stationService.getPendingStations());
    }

    /** Every station regardless of status — powers the admin overview map. */
    @GetMapping
    public ResponseEntity<List<Station>> getAllStations() {

        return ResponseEntity.ok(stationService.getAllStations());
    }

    @PutMapping("/{id}/approve")
    public ResponseEntity<Station> approveStation(@PathVariable Long id) {

        return ResponseEntity.ok(stationService.approveStation(id));
    }

    @PutMapping("/{id}/reject")
    public ResponseEntity<Station> rejectStation(@PathVariable Long id) {

        return ResponseEntity.ok(stationService.rejectStation(id));
    }
}
