package com.SoleHube.auth_service.dto;

import com.SoleHube.auth_service.Model.Role;

public record AdminUserResponse(String id, String email, String userName, Role role) { }
