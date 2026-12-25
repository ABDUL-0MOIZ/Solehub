package com.SoleHub.Admin_Service.repository;

import com.SoleHub.Admin_Service.model.AdminAuditEntry;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AdminAuditRepository extends JpaRepository<AdminAuditEntry, UUID> {
    List<AdminAuditEntry> findTop100ByOrderByCreatedAtDesc();
}
