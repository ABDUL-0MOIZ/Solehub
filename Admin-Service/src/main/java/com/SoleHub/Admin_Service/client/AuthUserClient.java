package com.SoleHub.Admin_Service.client;

import com.SoleHub.Admin_Service.dto.AdminUserResponse;
import com.SoleHub.Admin_Service.dto.ChangeRoleRequest;
import java.util.List;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;

@FeignClient(name = "auth-service")
public interface AuthUserClient {
    @GetMapping("/auth/admin/users")
    List<AdminUserResponse> listUsers(@RequestHeader("Authorization") String authorization);

    @PatchMapping("/auth/admin/users/{id}/role")
    AdminUserResponse changeRole(@PathVariable String id, @RequestHeader("Authorization") String authorization,
                                 @RequestBody ChangeRoleRequest request);
}
