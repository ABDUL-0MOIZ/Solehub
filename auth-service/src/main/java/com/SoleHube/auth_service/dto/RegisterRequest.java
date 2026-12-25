package com.SoleHube.auth_service.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record RegisterRequest(@Email(message = "Email is Required")  String email,@NotBlank String userName,
                            @NotBlank  String password) {
}
