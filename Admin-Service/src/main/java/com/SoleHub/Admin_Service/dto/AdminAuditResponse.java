package com.SoleHub.Admin_Service.dto;

import java.time.Instant;
import java.util.UUID;

public record AdminAuditResponse(UUID id, String actorEmail, String action, String targetUserId,
                                 String previousRole, String newRole, String outcome,
                                 Instant createdAt, Instant completedAt) { }
