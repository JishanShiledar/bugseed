package dev.bugseed.api;

import static dev.bugseed.support.TestData.ist;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.equalTo;

import dev.bugseed.support.Accounts;
import dev.bugseed.support.RunRequest;
import dev.bugseed.support.Session;
import dev.bugseed.support.TestData;
import java.util.UUID;
import org.testng.annotations.Test;

/** R7: a failed AI run is never charged and never counts toward the free limit. */
public class FailedRunApiTest {

    @Test(description = "R7: a failed Pro run is 502 and keeps every credit")
    public void failedProRunIsNotCharged() {
        Session pro = Accounts.newProUser();

        RunRequest.as(pro).notes(TestData.notesOfLength(3000)).aiFails().send().then()
                .statusCode(502).body("error.code", equalTo("AI_FAILED"));

        assertThat(Accounts.credits(pro)).isEqualTo(200);
        RunRequest.history(pro, 1).then()
                .statusCode(200)
                .body("items[0].status", equalTo("FAILED"))
                .body("items[0].chargedAs", equalTo("NONE"))
                .body("items[0].creditsUsed", equalTo(0));
    }

    @Test(description = "R7 R10: a failed run retried with the same key is charged once, for the success only")
    public void retryAfterFailureIsChargedOnce() {
        Session pro = Accounts.newProUser();
        String key = UUID.randomUUID().toString();
        String notes = TestData.notesOfLength(2000); // costs 2 credits

        RunRequest.as(pro).notes(notes).key(key).aiFails().send().then().statusCode(502);
        RunRequest.as(pro).notes(notes).key(key).send().then()
                .statusCode(201)
                .body("creditsUsed", equalTo(2))
                .body("creditsLeft", equalTo(198));

        assertThat(Accounts.credits(pro)).isEqualTo(198);
    }

    @Test(description = "R7: failed Free runs do not use up the 5 free runs")
    public void failedFreeRunsDoNotCount() {
        Session user = Accounts.newFreeUser();
        String today = ist("2026-12-03T11:00");

        RunRequest.as(user).at(today).aiFails().send().then().statusCode(502);
        RunRequest.as(user).at(today).aiFails().send().then().statusCode(502);

        for (int run = 1; run <= 5; run++) {
            RunRequest.as(user).at(today).send().then().statusCode(201);
        }
    }
}
