package com.evcharging.smart_ev_charging.config;

import com.evcharging.smart_ev_charging.security.JwtAuthenticationFilter;
import com.evcharging.smart_ev_charging.security.JwtUtil;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpMethod;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
public class SecurityConfig {

    private final JwtUtil jwtUtil;

    public SecurityConfig(JwtUtil jwtUtil) {
        this.jwtUtil = jwtUtil;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http) throws Exception {

        JwtAuthenticationFilter jwtAuthenticationFilter =
                new JwtAuthenticationFilter(jwtUtil);

        http
                .csrf(csrf -> csrf.disable())

                .formLogin(form -> form.disable())

                .httpBasic(basic -> basic.disable())

                .sessionManagement(session ->
                        session.sessionCreationPolicy(
                                SessionCreationPolicy.STATELESS
                        )
                )

                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(
                                "/api/auth/**",
                                "/api/users/register"
                        ).permitAll()

                        // static frontend (src/main/resources/static) — served
                        // from the same origin as the API, no auth needed to load it
                        .requestMatchers(
                                "/",
                                "/*.html",
                                "/css/**",
                                "/js/**",
                                "/favicon.ico"
                        ).permitAll()

                        .requestMatchers("/api/users/profile")
                        .hasRole("EV_USER")

                        // station-owner write actions — must be matched before the
                        // public GET rules below, since /api/stations/my would
                        // otherwise also satisfy the generic /api/stations/* GET rule
                        .requestMatchers(HttpMethod.GET, "/api/stations/my")
                        .hasRole("STATION_OWNER")

                        .requestMatchers(HttpMethod.POST, "/api/stations")
                        .hasRole("STATION_OWNER")

                        .requestMatchers(HttpMethod.POST, "/api/stations/*/chargers")
                        .hasRole("STATION_OWNER")

                        .requestMatchers(HttpMethod.PUT, "/api/chargers/*/status")
                        .hasRole("STATION_OWNER")

                        // public browsing — station search / station details / charger list
                        .requestMatchers(HttpMethod.GET,
                                "/api/stations",
                                "/api/stations/search",
                                "/api/stations/*",
                                "/api/stations/*/chargers"
                        ).permitAll()

                        // bookings — EV drivers create/view/cancel their own bookings
                        .requestMatchers(HttpMethod.POST, "/api/bookings")
                        .hasRole("EV_USER")

                        .requestMatchers(HttpMethod.GET, "/api/bookings/my")
                        .hasRole("EV_USER")

                        .requestMatchers(HttpMethod.PUT, "/api/bookings/*/cancel")
                        .hasRole("EV_USER")

                        // bookings — station owners see/manage bookings on their own stations
                        .requestMatchers(HttpMethod.GET, "/api/bookings/owner")
                        .hasRole("STATION_OWNER")

                        .requestMatchers(HttpMethod.PUT, "/api/bookings/*/status")
                        .hasAnyRole("STATION_OWNER", "ADMIN")

                        .requestMatchers("/api/admin/**")
                        .hasRole("ADMIN")

                        .anyRequest().authenticated()
                )

                .addFilterBefore(
                        jwtAuthenticationFilter,
                        UsernamePasswordAuthenticationFilter.class
                );

        return http.build();
    }
}