package com.evcharging.smart_ev_charging.dto;

import java.util.List;

public class AdminStats {

    private long totalUsers;
    private long totalStations;
    private long totalChargers;
    private long totalBookings;

    private long approvedStations;
    private long pendingStations;
    private long rejectedStations;

    private long newUsersThisWeek;
    private long newStationsThisWeek;
    private long newChargersThisWeek;
    private long newBookingsThisWeek;

    private List<ActivityItem> recentActivity;

    public long getTotalUsers() {
        return totalUsers;
    }

    public void setTotalUsers(long totalUsers) {
        this.totalUsers = totalUsers;
    }

    public long getTotalStations() {
        return totalStations;
    }

    public void setTotalStations(long totalStations) {
        this.totalStations = totalStations;
    }

    public long getTotalChargers() {
        return totalChargers;
    }

    public void setTotalChargers(long totalChargers) {
        this.totalChargers = totalChargers;
    }

    public long getTotalBookings() {
        return totalBookings;
    }

    public void setTotalBookings(long totalBookings) {
        this.totalBookings = totalBookings;
    }

    public long getApprovedStations() {
        return approvedStations;
    }

    public void setApprovedStations(long approvedStations) {
        this.approvedStations = approvedStations;
    }

    public long getPendingStations() {
        return pendingStations;
    }

    public void setPendingStations(long pendingStations) {
        this.pendingStations = pendingStations;
    }

    public long getRejectedStations() {
        return rejectedStations;
    }

    public void setRejectedStations(long rejectedStations) {
        this.rejectedStations = rejectedStations;
    }

    public long getNewUsersThisWeek() {
        return newUsersThisWeek;
    }

    public void setNewUsersThisWeek(long newUsersThisWeek) {
        this.newUsersThisWeek = newUsersThisWeek;
    }

    public long getNewStationsThisWeek() {
        return newStationsThisWeek;
    }

    public void setNewStationsThisWeek(long newStationsThisWeek) {
        this.newStationsThisWeek = newStationsThisWeek;
    }

    public long getNewChargersThisWeek() {
        return newChargersThisWeek;
    }

    public void setNewChargersThisWeek(long newChargersThisWeek) {
        this.newChargersThisWeek = newChargersThisWeek;
    }

    public long getNewBookingsThisWeek() {
        return newBookingsThisWeek;
    }

    public void setNewBookingsThisWeek(long newBookingsThisWeek) {
        this.newBookingsThisWeek = newBookingsThisWeek;
    }

    public List<ActivityItem> getRecentActivity() {
        return recentActivity;
    }

    public void setRecentActivity(List<ActivityItem> recentActivity) {
        this.recentActivity = recentActivity;
    }
}
