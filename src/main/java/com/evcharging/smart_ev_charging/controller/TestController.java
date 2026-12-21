package com.evcharging.smart_ev_charging.controller;

import com.evcharging.smart_ev_charging.security.JwtUtil;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class TestController {

    private final JwtUtil jwtUtil;

    public TestController(JwtUtil jwtUtil) {
        this.jwtUtil = jwtUtil;
    }

    @GetMapping("/test-token")
    public String testToken() {
        return jwtUtil.generateToken(
                "dheeraj@gmail.com",
                "EV_USER"
        );
    }
}