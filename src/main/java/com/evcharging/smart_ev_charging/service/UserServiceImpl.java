package com.evcharging.smart_ev_charging.service;

import com.evcharging.smart_ev_charging.entity.User;
import com.evcharging.smart_ev_charging.entity.UserRole;
import com.evcharging.smart_ev_charging.entity.UserStatus;
import com.evcharging.smart_ev_charging.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserServiceImpl(UserRepository userRepository,
                           PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public User createUser(User user) {

        if (userRepository.existsByEmail(user.getEmail())) {
            throw new RuntimeException("Email already registered");
        }

        user.setPassword(passwordEncoder.encode(user.getPassword()));

        // Self-registration may only create EV_USER or STATION_OWNER accounts.
        // ADMIN (or anything unrecognized/null) always falls back to EV_USER.
        if (user.getRole() == UserRole.STATION_OWNER) {
            user.setRole(UserRole.STATION_OWNER);
        } else {
            user.setRole(UserRole.EV_USER);
        }

        user.setStatus(UserStatus.ACTIVE);

        LocalDateTime now = LocalDateTime.now();

        user.setCreatedAt(now);
        user.setUpdatedAt(now);

        return userRepository.save(user);
    }
}