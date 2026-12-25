package com.SoleHube.API_GateWay.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.ReactiveJwtAuthenticationConverterAdapter;
import org.springframework.security.web.server.SecurityWebFilterChain;
import reactor.core.publisher.Mono;

@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {
    @Bean
    public SecurityWebFilterChain filterChain(ServerHttpSecurity http){
      return   http.csrf(ServerHttpSecurity.CsrfSpec::disable)
                .authorizeExchange(exchange->{
                    exchange.pathMatchers("/auth/register", "/auth/login", "/auth/Login", "/actuator/health", "/actuator/info").permitAll()
                            .pathMatchers(HttpMethod.GET, "/api/v1/products/**", "/api/v1/categories/**", "/api/v1/brands/**").permitAll()
                            .pathMatchers("/api/v1/admin/**").hasAnyAuthority("ADMIN")
                            .pathMatchers("/api/v1/staff/**").hasAnyAuthority("EMPLOYEE")
                            .anyExchange().authenticated();
                }).oauth2ResourceServer(oauth2 ->
                      oauth2.jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter()))).build();
    }
    @Bean
    public Converter<Jwt, Mono<AbstractAuthenticationToken>>
    jwtAuthenticationConverter() {

        JwtAuthenticationConverter converter =
                new JwtAuthenticationConverter();

        converter.setJwtGrantedAuthoritiesConverter(jwt -> {

            String role = jwt.getClaimAsString("role");

            if (role == null) {
                return java.util.List.of();
            }

            return java.util.List.of(
                    new org.springframework.security.core.authority.SimpleGrantedAuthority(
                            role
                    )
            );
        });

        return new ReactiveJwtAuthenticationConverterAdapter(
                converter
        );
    }
}
