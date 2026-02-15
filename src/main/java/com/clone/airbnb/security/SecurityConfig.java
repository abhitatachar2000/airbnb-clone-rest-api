package com.clone.airbnb.security;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity // Asks spring to use this custom config for security instead of the default configuration
@RequiredArgsConstructor
public class SecurityConfig {
    @Bean
    public SecurityFilterChain securityFilterChain (HttpSecurity http) {
        http
                .csrf(csrf -> csrf.disable()) // we don't need this now cause we don't have a UI and I don't want to restrict POST, PUT and DELETE calls.
                .authorizeHttpRequests(auth -> {
                    auth.requestMatchers("/api/v1/health").permitAll() // excluding the health check endpoint from the list of authenticated endpoints.
                            .anyRequest().authenticated();
                }).httpBasic(Customizer.withDefaults());
        return http.build();
    }
}
