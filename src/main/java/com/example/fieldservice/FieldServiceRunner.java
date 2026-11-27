package com.example.fieldservice;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class FieldServiceRunner {
    public static void main(String[] args) throws Exception {
        if (args.length != 1) throw new IllegalArgumentException("usage: FieldServiceRunner <refresh-token>");
        SessionRotationClient client = new SessionRotationClient();
        String envelope = client.refresh(args[0]);
        String rotatedRefreshToken = value(envelope, "refresh_token");
        String sessionId = value(envelope, "session_id");
        System.out.println("refresh response: session=" + sessionId + " rotated=" + !rotatedRefreshToken.isBlank());

        FieldServiceWorkflow workflow = new FieldServiceWorkflow();
        FieldServiceWorkflow.Photo photo = new FieldServiceWorkflow.Photo("WO-1042", "rear-brake.jpg");
        FieldServiceWorkflow.FollowUpResult active = workflow.followUp(sessionId, photo);
        System.out.println("dispatch: " + active.status() + " accepted=" + active.accepted());

        client.revoke(sessionId);
        workflow.revoke(sessionId);
        FieldServiceWorkflow.FollowUpResult revoked = workflow.followUp(sessionId, photo);
        System.out.println("after revoke: " + revoked.status() + " accepted=" + revoked.accepted());
    }

    private static String value(String json, String key) {
        Matcher matcher = Pattern.compile("\\\"" + Pattern.quote(key) + "\\\"\\s*:\\s*\\\"([^\\\"]*)\\\"").matcher(json);
        if (!matcher.find()) throw new IllegalStateException("refresh response missing " + key);
        return matcher.group(1);
    }
}
