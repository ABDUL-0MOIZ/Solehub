package com.SoleHube.auth_service.service;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Value;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
@Service
public class jwtService {
    @Value("${security.jwt.access-token-ttl-minutes:60}")
    private long accessTokenTtlMinutes;

    private final JwtEncoder jwtEncoder;
    private final JwtDecoder jwtDecoder;

    public jwtService(JwtEncoder jwtEncoder, JwtDecoder jwtDecoder) {
        this.jwtEncoder = jwtEncoder;
        this.jwtDecoder = jwtDecoder;
    }

    public String junrateJwts(UserDetails userDetails){
        Instant now=Instant.now();
        String role=userDetails.getAuthorities().stream().findFirst().map(GrantedAuthority::getAuthority).orElse("ROLE_USER");
        JwtClaimsSet claimsSet=JwtClaimsSet.builder().issuer("SoleHube-Auth").subject(userDetails.getUsername()).issuedAt(now)
                .expiresAt(now.plus(accessTokenTtlMinutes, ChronoUnit.MINUTES)).claim("role",role).build();
        return jwtEncoder.encode(JwtEncoderParameters.from(claimsSet)).getTokenValue();
    }
    public boolean isValid(String token,UserDetails userDetails){
 return extractEmail(token).equals(userDetails.getUsername());
    }
    public String extractEmail(String token){
        Jwt jwt = jwtDecoder.decode(token);
        return jwt.getSubject();
    }
}
