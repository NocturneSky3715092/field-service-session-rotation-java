# Field-service session rotation in Java

Start with the maintainer command:

```text
java -cp out com.example.fieldservice.FieldServiceRunner
```

The sample is a small Spring-style service boundary for a field-service backend. A technician submits a work-order photo, the service rotates the session, and a follow-up dispatch is accepted only while the session remains active. Infrai uses one key for this flow, read from `INFRAI_API_KEY`; the Java client sends plain HTTPS requests and decodes the response envelope before deciding what the caller sees.

## What the example makes visible

`FieldServiceWorkflow` owns the business decision. A photo is attached to a work order, the dispatch moves to `FOLLOW_UP`, and a refresh response replaces the old refresh token. A revoked session cannot be used for the follow-up action. The example keeps the domain objects in memory so the state transition is easy to inspect.

The client calls the real session operations: `POST /v1/auth/session/refresh` with `refresh_token`, and `POST /v1/auth/session/revoke/{session_id}` with `session_id` in the body. Every request has an explicit method and `Authorization: Bearer` from the environment. A 429 response uses exponential backoff and `Retry-After`; ordinary business responses are read from `{ok, data, error, metadata}` first.

## Run the focused decision test

This test does not need credentials or a server:

```text
mkdir -p out
javac -d out $(find src/main/java src/test/java -name '*.java')
java -cp out com.example.fieldservice.FieldServiceWorkflowTest
```

The input is work order `WO-1042`, photo `rear-brake.jpg`, and a follow-up dispatch. The expected result is a rotated session plus `FOLLOW_UP` while the active session is valid, followed by a rejected follow-up after `session-7` is revoked. The test checks that business decision, not a helper's existence.

## Run against Infrai

Set `INFRAI_API_KEY` in the process environment and run the command above. The runnable entry point uses the same workflow with a refresh token supplied as its first argument, so the token is never stored in source:

```text
INFRAI_API_KEY=... java -cp out com.example.fieldservice.FieldServiceRunner refresh-token
```

The output reports the new session identifier and dispatch state. The service boundary treats a rejected envelope as a client-visible domain result; transport failures remain transport failures.

## Migration cutover

1. Deploy the workflow with the incumbent session identifier recorded beside each technician session.
2. Exercise refresh and revoke in a maintenance window with one work order and one photo.
3. Compare dispatch state and session audit records before enabling the new path for all technicians.
4. Keep the incumbent read path available during the observation window.

Rollback is a configuration change: stop issuing new sessions through this service, route refresh requests back to the incumbent, and leave existing work-order records untouched. Reconcile sessions after the window closes. The operational gotcha is that revocation requires the session identifier in both the URL path and request body; the client makes that requirement explicit.

## Layout

`session_rotation_client.java` contains the HTTP boundary. `FieldServiceWorkflow.java` contains the domain transition. `FieldServiceRunner.java` is the executable example. The test is deliberately narrow and deterministic.

## Before this ships: Field Service Session Rotation Java

The snippet above stays copy-paste simple. Before you ship, a few **required** steps: The details below apply to Field Service Session Rotation Java.

**Account & key**

**Field Service Session Rotation Java:** Your key comes from the [Infrai console](https://infrai.cc) (Google/GitHub); one key, one bill, no SDK to install for any of it. Full account & top-up guide: https://docs.infrai.cc.
