package com.evcharging.smart_ev_charging.dto;

import com.evcharging.smart_ev_charging.entity.Charger;
import com.evcharging.smart_ev_charging.entity.StationStatus;

import java.util.List;

/**
 * What the public "find stations" search returns: the station's own fields
 * flattened out, plus the distance from the point the caller searched from
 * and the list of chargers it has (so the frontend doesn't need a second
 * round trip per station).
 */
public class StationSearchResult {

    private Long id;
    private String name;
    private String address;
    private Double latitude;
    private Double longitude;
    private StationStatus status;
    private Double distanceKm;
    private String ownerName;
    private List<Charger> chargers;

    public StationSearchResult() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public Double getLatitude() {
        return latitude;
    }

    public void setLatitude(Double latitude) {
        this.latitude = latitude;
    }

    public Double getLongitude() {
        return longitude;
    }

    public void setLongitude(Double longitude) {
        this.longitude = longitude;
    }

    public StationStatus getStatus() {
        return status;
    }

    public void setStatus(StationStatus status) {
        this.status = status;
    }

    public Double getDistanceKm() {
        return distanceKm;
    }

    public void setDistanceKm(Double distanceKm) {
        this.distanceKm = distanceKm;
    }

    public String getOwnerName() {
        return ownerName;
    }

    public void setOwnerName(String ownerName) {
        this.ownerName = ownerName;
    }

    public List<Charger> getChargers() {
        return chargers;
    }

    public void setChargers(List<Charger> chargers) {
        this.chargers = chargers;
    }
}
