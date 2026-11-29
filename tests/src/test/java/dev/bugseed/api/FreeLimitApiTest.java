package dev.bugseed.api;

import static dev.bugseed.support.TestData.ist;
import static org.hamcrest.Matchers.equalTo;

import dev.bugseed.support.Accounts;
import dev.bugseed.support.RunRequest;
import dev.bugseed.support.Session;
import org.testng.annotations.Test;

/** Free plan limit: R1 (5 per day), R2 (resets at 00:00 IST), R8 (429 over the limit). */
public class FreeLimitApiTest {

    @Test(description = "R1 R8: 5 free runs per day, the 6th is 429 DAILY_LIMIT_REACHED")
    public void sixthFreeRunIsRejected() {
        Session user = Accounts.newFreeUser();
        String today = ist("2026-12-01T10:00");

        for (int run = 1; run <= 5; run++) {
            RunRequest.as(user).at(today).send().then()
                    .statusCode(201)
                    .body("freeRunsLeft", equalTo(5 - run));
        }

        RunRequest.as(user).at(today).send().then()
                .statusCode(429)
                .body("error.code", equalTo("DAILY_LIMIT_REACHED"));
    }

    @Test(description = "R2: the count resets at 00:00 IST, not at 00:00 UTC (05:30 IST)")
    public void limitResetsAtMidnightIst() {
        Session user = Accounts.newFreeUser();

        // 03:00 IST on 1 Dec is still 30 Nov in UTC
        for (int run = 1; run <= 5; run++) {
            RunRequest.as(user).at(ist("2026-12-01T03:00")).send().then().statusCode(201);
        }

        // 06:00 IST is a new day in UTC, but the same day in IST: still blocked
        RunRequest.as(user).at(ist("2026-12-01T06:00")).send().then()
                .statusCode(429).body("error.code", equalTo("DAILY_LIMIT_REACHED"));
        RunRequest.as(user).at(ist("2026-12-01T23:59")).send().then().statusCode(429);

        // just after midnight IST: a new day with 5 fresh runs
        RunRequest.as(user).at(ist("2026-12-02T00:01")).send().then()
                .statusCode(201).body("freeRunsLeft", equalTo(4));
    }
}
