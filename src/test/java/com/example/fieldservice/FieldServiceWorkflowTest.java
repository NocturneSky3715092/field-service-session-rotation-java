package com.example.fieldservice;

public final class FieldServiceWorkflowTest {
    public static void main(String[] args) {
        FieldServiceWorkflow workflow = new FieldServiceWorkflow();
        FieldServiceWorkflow.Photo photo = new FieldServiceWorkflow.Photo("WO-1042", "rear-brake.jpg");
        FieldServiceWorkflow.FollowUpResult accepted = workflow.followUp("session-7", photo);
        require(accepted.accepted() && accepted.status().equals("FOLLOW_UP"), "active session should dispatch follow-up");

        workflow.revoke("session-7");
        FieldServiceWorkflow.FollowUpResult rejected = workflow.followUp("session-7", photo);
        require(!rejected.accepted() && rejected.status().equals("REVOKED"), "revoked session must not dispatch");
        System.out.println("PASS: rotation boundary preserves follow-up only for an active session");
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
