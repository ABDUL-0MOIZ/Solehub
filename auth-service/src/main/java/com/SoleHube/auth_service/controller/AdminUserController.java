package com.SoleHube.auth_service.controller;

import com.SoleHube.auth_service.Model.User;
import com.SoleHube.auth_service.Repository.UserRepository;
import com.SoleHube.auth_service.dto.AdminUserResponse;
import com.SoleHube.auth_service.dto.ChangeUserRoleRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** Privileged identity operations; called by Admin Service with the administrator's JWT. */
@RestController
@RequestMapping("/auth/admin/users")
@PreAuthorize("hasAuthority('ADMIN')")
public class AdminUserController {
    private final UserRepository users;
    public AdminUserController(UserRepository users) { this.users = users; }

    @GetMapping
    public List<AdminUserResponse> listUsers() {
        return users.findAll().stream().map(AdminUserController::toResponse).toList();
    }

    @PatchMapping("/{id}/role")
    public AdminUserResponse changeRole(@PathVariable String id, @Valid @RequestBody ChangeUserRoleRequest request,
                                        Authentication authentication) {
        User user = users.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (user.getEmail().equalsIgnoreCase(authentication.getName()) && request.role() != user.getRole()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Administrators cannot change their own role");
        }
        if (user.getRole() == com.SoleHube.auth_service.Model.Role.ADMIN
                && request.role() != com.SoleHube.auth_service.Model.Role.ADMIN
                && users.countByRole(com.SoleHube.auth_service.Model.Role.ADMIN) <= 1) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "At least one ADMIN account must remain");
        }
        user.setRole(request.role());
        return toResponse(users.save(user));
    }

    private static AdminUserResponse toResponse(User user) {
        return new AdminUserResponse(user.getId(), user.getEmail(), user.getUserName(), user.getRole());
    }
}
