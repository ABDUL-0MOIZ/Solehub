package com.SoleHub.Inventory_Service.config;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

/** Checks the shared secret used only by trusted backend services, never by browser clients. */
@Component
public class InternalServiceTokenValidator {
    private final String expectedToken;

    public InternalServiceTokenValidator(@Value("${solehub.security.internal-service-token:}") String expectedToken) {
        this.expectedToken = expectedToken;
    }

    public void requireValid(String suppliedToken) {
        if (expectedToken.isBlank() || suppliedToken == null
                || !MessageDigest.isEqual(expectedToken.getBytes(StandardCharsets.UTF_8),
                        suppliedToken.getBytes(StandardCharsets.UTF_8))) {
            throw new AccessDeniedException("A trusted service credential is required for this operation");
        }
    }
}
