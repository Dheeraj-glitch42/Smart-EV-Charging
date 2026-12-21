package com.evcharging.smart_ev_charging.service;

import com.evcharging.smart_ev_charging.entity.Charger;
import com.evcharging.smart_ev_charging.entity.ChargerStatus;

import java.util.List;

public interface ChargerService {

    Charger addCharger(Long stationId, Charger charger, String ownerEmail);

    List<Charger> getChargersByStation(Long stationId);

    Charger updateChargerStatus(Long chargerId, ChargerStatus status, String ownerEmail);
}
