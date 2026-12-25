package com.SoleHub.Admin_Service.dto;

import jakarta.validation.constraints.NotBlank;

public record ChangeRoleRequest(@NotBlank String role) { }
