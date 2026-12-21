package com.evcharging.smart_ev_charging.service;

import com.evcharging.smart_ev_charging.dto.AdminStats;
import com.evcharging.smart_ev_charging.entity.User;
import com.evcharging.smart_ev_charging.entity.UserStatus;

import java.util.List;

public interface AdminService {

    AdminStats getDashboardStats();

    List<User> getAllUsers();

    User updateUserStatus(Long userId, UserStatus status);
}
