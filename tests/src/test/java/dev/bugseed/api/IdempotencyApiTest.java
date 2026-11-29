package dev.bugseed.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.equalTo;

import dev.bugseed.support.Accounts;
import dev.bugseed.support.Db;
import dev.bugseed.support.RunRequest;
import dev.bugseed.support.Session;
import io.restassured.response.Response;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.testng.annotations.Test;

/** R10: the same request sent twice with the same Idempotency-Key is charged once. */
public class IdempotencyApiTest {

    @Test(description = "R10: a repeated key returns the original run and charges once")
    public void repeatedKeyIsChargedOnce() {
        Session pro = Accounts.newProUser();
        String key = UUID.randomUUID().toString();

        String firstRunId = RunRequest.as(pro).key(key).send().then()
                .statusCode(201).body("creditsLeft", equalTo(199))
                .extract().path("runId");

        RunRequest.as(pro).key(key).send().then()
                .statusCode(201)
                .header("Idempotent-Replay", "true")
                .body("runId", equalTo(firstRunId))
                .body("creditsLeft", equalTo(199));

        assertThat(Accounts.credits(pro)).isEqualTo(199);
        assertThat(Db.runCount(pro.userId())).as("runs saved").isEqualTo(1);
    }

    @Test(description = "R10: a double click (two requests at the same moment, same key) is charged once")
    public void doubleClickIsChargedOnce() {
        Session pro = Accounts.newProUser();
        String key = UUID.randomUUID().toString();

        // Send both requests at the same time, like a fast double click.
        List<CompletableFuture<Response>> clicks = List.of(
                CompletableFuture.supplyAsync(() -> RunRequest.as(pro).key(key).send()),
                CompletableFuture.supplyAsync(() -> RunRequest.as(pro).key(key).send()));
        List<Response> responses = clicks.stream().map(CompletableFuture::join).toList();

        assertThat(responses).allSatisfy(response -> assertThat(response.statusCode()).isEqualTo(201));
        assertThat(responses.get(0).<String>path("runId")).isEqualTo(responses.get(1).path("runId"));
        assertThat(Accounts.credits(pro)).isEqualTo(199);
        assertThat(Db.runCount(pro.userId())).as("runs saved").isEqualTo(1);
    }
}
