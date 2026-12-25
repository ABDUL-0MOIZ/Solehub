package com.SoleHub.Admin_Service.service;

import com.SoleHub.Admin_Service.client.AuthUserClient;
import com.SoleHub.Admin_Service.dto.AdminAuditResponse;
import com.SoleHub.Admin_Service.dto.AdminUserResponse;
import com.SoleHub.Admin_Service.dto.ChangeRoleRequest;
import com.SoleHub.Admin_Service.model.AdminAuditEntry;
import com.SoleHub.Admin_Service.repository.AdminAuditRepository;
import feign.FeignException;
import java.util.List;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AdminService {
    private final AuthUserClient authUsers;
    private final AdminAuditRepository audit;
    public AdminService(AuthUserClient authUsers, AdminAuditRepository audit) {
        this.authUsers = authUsers; this.audit = audit;
    }

    public List<AdminUserResponse> users(String jwt) { return authUsers.listUsers(jwt); }

    public AdminUserResponse changeRole(String actor, String jwt, String userId, String role) {
        String normalized = role.trim().toUpperCase();
        if (!List.of("USER", "EMPLOYEE", "ADMIN").contains(normalized))
            throw new ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST, "Role must be USER, EMPLOYEE, or ADMIN");

        // Keep an audit row even when Auth Service rejects or is temporarily unavailable.
        AdminAuditEntry entry = audit.save(new AdminAuditEntry(actor, userId, normalized));
        try {
            AdminUserResponse previous = authUsers.listUsers(jwt).stream()
                    .filter(user -> user.id().equals(userId)).findFirst()
                    .orElseThrow(() -> new ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND, "User not found"));
            AdminUserResponse updated = authUsers.changeRole(userId, jwt, new ChangeRoleRequest(normalized));
            entry.complete(previous.role());
            audit.save(entry);
            return updated;
        } catch (RuntimeException failure) {
            entry.fail(failure instanceof FeignException ? "Auth Service returned an error" : "Role change could not be completed");
            audit.save(entry);
            if (failure instanceof ResponseStatusException status) throw status;
            if (failure instanceof FeignException feign && feign.status() > 0)
                throw new ResponseStatusException(HttpStatusCode.valueOf(feign.status()), "Auth Service rejected the role change");
            throw new ResponseStatusException(org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE,
                    "Auth Service is unavailable; inspect admin audit history before retrying");
        }
    }

    public List<AdminAuditResponse> auditHistory() {
        return audit.findTop100ByOrderByCreatedAtDesc().stream().map(entry -> new AdminAuditResponse(
                entry.getId(), entry.getActorEmail(), entry.getAction(), entry.getTargetUserId(),
                entry.getPreviousRole(), entry.getNewRole(), entry.getOutcome(), entry.getCreatedAt(),
                entry.getCompletedAt())).toList();
    }
}
