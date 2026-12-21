package com.evcharging.smart_ev_charging.controller;

import com.evcharging.smart_ev_charging.entity.Charger;
import com.evcharging.smart_ev_charging.entity.ChargerStatus;
import com.evcharging.smart_ev_charging.service.ChargerService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ChargerController {

    private final ChargerService chargerService;

    public ChargerController(ChargerService chargerService) {
        this.chargerService = chargerService;
    }

    @PostMapping("/stations/{stationId}/chargers")
    public ResponseEntity<Charger> addCharger(@PathVariable Long stationId,
                                               @RequestBody Charger charger,
                                               Authentication authentication) {

        Charger saved = chargerService.addCharger(stationId, charger, authentication.getName());

        return new ResponseEntity<>(saved, HttpStatus.CREATED);
    }

    @GetMapping("/stations/{stationId}/chargers")
    public ResponseEntity<List<Charger>> getChargersByStation(@PathVariable Long stationId) {

        return ResponseEntity.ok(chargerService.getChargersByStation(stationId));
    }

    @PutMapping("/chargers/{chargerId}/status")
    public ResponseEntity<Charger> updateChargerStatus(@PathVariable Long chargerId,
                                                         @RequestBody Map<String, String> body,
                                                         Authentication authentication) {

        ChargerStatus status = ChargerStatus.valueOf(body.get("status"));

        Charger updated = chargerService.updateChargerStatus(chargerId, status, authentication.getName());

        return ResponseEntity.ok(updated);
    }
}
