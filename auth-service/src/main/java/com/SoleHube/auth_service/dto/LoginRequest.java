package com.SoleHube.auth_service.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record LoginRequest(@Email(message = "Email required") String email,@NotBlank(message = "Password Required") String password) {
}
