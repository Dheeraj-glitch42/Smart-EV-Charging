package com.evcharging.smart_ev_charging.repository;

import com.evcharging.smart_ev_charging.entity.User;
import com.evcharging.smart_ev_charging.entity.UserRole;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    long countByCreatedAtAfter(LocalDateTime after);

    List<User> findByRoleOrderByCreatedAtDesc(UserRole role);

    List<User> findAllByOrderByCreatedAtDesc();
}