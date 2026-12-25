package com.SoleHub.Admin_Service.controller;

import com.SoleHub.Admin_Service.dto.AdminAuditResponse;
import com.SoleHub.Admin_Service.dto.AdminUserResponse;
import com.SoleHub.Admin_Service.dto.ChangeRoleRequest;
import com.SoleHub.Admin_Service.service.AdminService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin")
public class AdminController {
    private final AdminService service;
    public AdminController(AdminService service) { this.service = service; }

    @GetMapping("/users")
    public List<AdminUserResponse> users(@RequestHeader("Authorization") String jwt) { return service.users(jwt); }

    @PatchMapping("/users/{userId}/role")
    public AdminUserResponse changeRole(@PathVariable String userId, @AuthenticationPrincipal Jwt jwt,
            @RequestHeader("Authorization") String authorization, @Valid @RequestBody ChangeRoleRequest request) {
        return service.changeRole(jwt.getSubject(), authorization, userId, request.role());
    }

    @GetMapping("/audit")
    public List<AdminAuditResponse> audit() { return service.auditHistory(); }
}
