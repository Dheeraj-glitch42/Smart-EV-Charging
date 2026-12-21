package com.evcharging.smart_ev_charging.controller;

import com.evcharging.smart_ev_charging.dto.LoginRequest;
import com.evcharging.smart_ev_charging.dto.LoginResponse;
import com.evcharging.smart_ev_charging.service.AuthService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(
            @RequestBody LoginRequest request) {

        LoginResponse response = authService.login(request);

        return ResponseEntity.ok(response);
    }
}