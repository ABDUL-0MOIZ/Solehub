package com.SoleHub.Admin_Service.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "admin_audit_entries")
public class AdminAuditEntry {
    @Id private UUID id;
    @Column(nullable = false, length = 320) private String actorEmail;
    @Column(nullable = false, length = 80) private String action;
    @Column(nullable = false, length = 100) private String targetUserId;
    @Column(length = 20) private String previousRole;
    @Column(nullable = false, length = 20) private String newRole;
    @Column(nullable = false, length = 20) private String outcome;
    @Column(length = 500) private String failureReason;
    @Column(nullable = false) private Instant createdAt;
    private Instant completedAt;

    protected AdminAuditEntry() { }
    public AdminAuditEntry(String actor, String target, String newRole) {
        this.id = UUID.randomUUID(); this.actorEmail = actor; this.action = "CHANGE_USER_ROLE";
        this.targetUserId = target; this.newRole = newRole; this.outcome = "REQUESTED"; this.createdAt = Instant.now();
    }
    public void complete(String previousRole) { this.previousRole = previousRole; this.outcome = "SUCCEEDED"; this.completedAt = Instant.now(); }
    public void fail(String reason) { this.outcome = "FAILED"; this.failureReason = reason; this.completedAt = Instant.now(); }
    public UUID getId() { return id; }
    public String getActorEmail() { return actorEmail; }
    public String getAction() { return action; }
    public String getTargetUserId() { return targetUserId; }
    public String getPreviousRole() { return previousRole; }
    public String getNewRole() { return newRole; }
    public String getOutcome() { return outcome; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getCompletedAt() { return completedAt; }
}
