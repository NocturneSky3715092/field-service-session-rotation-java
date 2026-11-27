package com.example.fieldservice;

import java.util.HashSet;
import java.util.Set;

public final class FieldServiceWorkflow {
    public record Photo(String workOrderId, String fileName) {}
    public record Dispatch(String workOrderId, String status) {}
    public record FollowUpResult(String sessionId, String status, boolean accepted) {}

    private final Set<String> revokedSessions = new HashSet<>();

    public void revoke(String sessionId) {
        revokedSessions.add(sessionId);
    }

    public FollowUpResult followUp(String sessionId, Photo photo) {
        if (revokedSessions.contains(sessionId)) return new FollowUpResult(sessionId, "REVOKED", false);
        if (photo.fileName().isBlank()) return new FollowUpResult(sessionId, "PHOTO_REQUIRED", false);
        return new FollowUpResult(sessionId, "FOLLOW_UP", true);
    }
}
