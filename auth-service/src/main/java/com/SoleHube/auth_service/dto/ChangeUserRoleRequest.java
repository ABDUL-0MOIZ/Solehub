package com.SoleHube.auth_service.dto;

import com.SoleHube.auth_service.Model.Role;
import jakarta.validation.constraints.NotNull;

public record ChangeUserRoleRequest(@NotNull Role role) { }
