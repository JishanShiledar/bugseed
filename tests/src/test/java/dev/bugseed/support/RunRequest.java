package dev.bugseed.support;

import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import java.util.Map;

/**
 * Builds one POST /api/runs call. Reads like a sentence in the tests:
 *
 * <pre>
 *   RunRequest.as(user).notes("...").at(ist("2026-12-01T03:00")).key("k-1").send();
 * </pre>
 */
public final class RunRequest {

    private final Session session;
    private String notes = TestData.SHORT_NOTES;
    private String testNow;
    private String idempotencyKey;
    private boolean aiFails;
    private String promptVersion;

    private RunRequest(Session session) {
        this.session = session;
    }

    public static RunRequest as(Session session) {
        return new RunRequest(session);
    }

    public RunRequest notes(String notes) {
        this.notes = notes;
        return this;
    }

    /** Pretend it is this moment (header X-Test-Now, test mode only). */
    public RunRequest at(String isoDateTime) {
        this.testNow = isoDateTime;
        return this;
    }

    /** Header Idempotency-Key (R10). */
    public RunRequest key(String idempotencyKey) {
        this.idempotencyKey = idempotencyKey;
        return this;
    }

    /** Header X-Prompt-Version (spec section 6); null sends no header. */
    public RunRequest promptVersion(String version) {
        this.promptVersion = version;
        return this;
    }

    /** Make the mock AI fail (header X-Mock-AI: fail, test mode only). */
    public RunRequest aiFails() {
        this.aiFails = true;
        return this;
    }

    public Response send() {
        RequestSpecification request = Api.as(session).body(Map.of("notes", notes));
        if (testNow != null) {
            request.header("X-Test-Now", testNow);
        }
        if (idempotencyKey != null) {
            request.header("Idempotency-Key", idempotencyKey);
        }
        if (aiFails) {
            request.header("X-Mock-AI", "fail");
        }
        if (promptVersion != null) {
            request.header("X-Prompt-Version", promptVersion);
        }
        return request.post("/api/runs");
    }

    /** GET /api/runs?page=N */
    public static Response history(Session session, Object page) {
        return Api.as(session).queryParam("page", page).get("/api/runs");
    }
}
