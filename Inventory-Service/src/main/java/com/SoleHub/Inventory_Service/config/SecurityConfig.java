package com.SoleHub.Inventory_Service.config;

import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class SecurityConfig {
    @Bean
    SecurityFilterChain inventorySecurity(HttpSecurity http) throws Exception {
        return http.csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/actuator/health", "/actuator/info").permitAll()

                        // These endpoints authenticate trusted backend callers using
                        // X-Internal-Service-Token in InventoryController. Do not require
                        // a user JWT before the controller can validate that service token.
                        .requestMatchers(HttpMethod.POST,
                                "/api/v1/inventory/stock/*/reservations",
                                "/api/v1/inventory/reservations/*/release",
                                "/api/v1/inventory/reservations/*/commit")
                        .permitAll()

                        .requestMatchers(HttpMethod.POST, "/api/v1/inventory/stock")
                        .hasAnyAuthority("ADMIN", "EMPLOYEE")
                        .requestMatchers(HttpMethod.PATCH, "/api/v1/inventory/stock/*/adjustments")
                        .hasAnyAuthority("ADMIN", "EMPLOYEE")
                        .requestMatchers(HttpMethod.GET, "/api/v1/inventory/stock/*/movements")
                        .hasAnyAuthority("ADMIN", "EMPLOYEE")
                        .anyRequest().authenticated())
                .oauth2ResourceServer(oauth -> oauth.jwt(jwt -> jwt.jwtAuthenticationConverter(roleConverter())))
                .build();
    }

    @Bean
    public Converter<Jwt, AbstractAuthenticationToken> roleConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(jwt -> {
            String role = jwt.getClaimAsString("role");
            return role == null ? List.of() : List.of(new SimpleGrantedAuthority(role));
        });
        return converter;
    }
}
