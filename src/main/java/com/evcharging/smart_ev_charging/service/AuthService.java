package com.evcharging.smart_ev_charging.service;

import com.evcharging.smart_ev_charging.dto.LoginRequest;
import com.evcharging.smart_ev_charging.dto.LoginResponse;
import com.evcharging.smart_ev_charging.entity.User;
import com.evcharging.smart_ev_charging.entity.UserStatus;
import com.evcharging.smart_ev_charging.repository.UserRepository;
import com.evcharging.smart_ev_charging.security.JwtUtil;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    public AuthService(UserRepository userRepository,
                       PasswordEncoder passwordEncoder,
                       JwtUtil jwtUtil) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
    }

    public LoginResponse login(LoginRequest request) {

        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new RuntimeException("Invalid email or password"));

        if (!passwordEncoder.matches(
                request.getPassword(),
                user.getPassword())) {

            throw new RuntimeException("Invalid email or password");
        }

        if (user.getStatus() == UserStatus.SUSPENDED) {
            throw new RuntimeException("This account has been suspended. Contact the admin.");
        }

        String token = jwtUtil.generateToken(
                user.getEmail(),
                user.getRole().name()
        );

        return new LoginResponse(
                "Login successful",
                token,
                user.getRole().name()
        );
    }
}