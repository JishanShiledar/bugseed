package dev.bugseed.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.emptyOrNullString;
import static org.hamcrest.Matchers.nullValue;

import dev.bugseed.support.Accounts;
import dev.bugseed.support.Db;
import dev.bugseed.support.RunRequest;
import dev.bugseed.support.Session;
import dev.bugseed.support.TestData;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

/** Runs: R4 (credit cost), R5 (notes length), R6 (no Pro limit), R9 (not enough credits). */
public class RunsApiTest {

    @Test(description = "Spec section 4: a run returns action items in the documented shape")
    public void runReturnsActionItems() {
        Session user = Accounts.newFreeUser();

        RunRequest.as(user).send().then()
                .statusCode(201)
                .body("runId", not(emptyOrNullString()))
                .body("chargedAs", equalTo("FREE"))
                .body("creditsUsed", equalTo(0))
                .body("freeRunsLeft", equalTo(4))
                .body("actionItems", hasSize(3))
                .body("actionItems[0].task", not(emptyOrNullString()))
                .body("actionItems[0].dueDate", matchesPattern("\\d{4}-\\d{2}-\\d{2}"))
                .body("actionItems[2].owner", nullValue());
    }

    @DataProvider
    public Object[][] promptVersions() {
        return new Object[][] {
                // header sent (null = none), version the app must report
                {null, "v1"},
                {"v1", "v1"},
                {"v2", "v2"},
        };
    }

    @Test(dataProvider = "promptVersions", description = "Spec section 6: X-Prompt-Version picks the prompt, v1 by default")
    public void promptVersionIsReported(String sent, String expected) {
        Session user = Accounts.newFreeUser();

        RunRequest.as(user).promptVersion(sent).send().then()
                .statusCode(201)
                .header("X-Prompt-Version", expected);
    }

    @Test(description = "Spec section 6: an unknown prompt version is 400 and nothing is used up")
    public void unknownPromptVersionIsRejected() {
        Session user = Accounts.newFreeUser();

        RunRequest.as(user).promptVersion("v9").send().then()
                .statusCode(400).body("error.code", equalTo("VALIDATION_ERROR"));

        assertThat(Db.runCount(user.userId())).as("runs saved").isZero();
        Accounts.me(user).then().body("freeRunsLeft", equalTo(5));
    }

    @DataProvider
    public Object[][] invalidNotes() {
        return new Object[][] {
                {"empty", ""},
                {"only spaces", "     "},
                {"5,001 characters", TestData.notesOfLength(5001)},
        };
    }

    @Test(dataProvider = "invalidNotes", description = "R5: notes outside 1 to 5,000 characters are 400")
    public void invalidNotesAreRejected(String name, String notes) {
        Session user = Accounts.newFreeUser();

        RunRequest.as(user).notes(notes).send().then()
                .statusCode(400).body("error.code", equalTo("VALIDATION_ERROR"));

        assertThat(Db.runCount(user.userId())).as("no run saved for bad notes").isZero();
    }

    @DataProvider
    public Object[][] creditCosts() {
        return new Object[][] {
                // notes, expected credits
                {TestData.notesOfLength(1), 1},
                {TestData.notesOfLength(1000), 1},
                {TestData.notesOfLength(1001), 2},
                {TestData.notesOfLength(5000), 5},
                {"   " + TestData.notesOfLength(1000) + "   ", 1}, // spaces are trimmed first
        };
    }

    @Test(dataProvider = "creditCosts", description = "R4 R5: 1 credit per started 1,000 characters, after trimming")
    public void proRunCostsCreditsByLength(String notes, int expectedCredits) {
        Session pro = Accounts.newProUser();

        RunRequest.as(pro).notes(notes).send().then()
                .statusCode(201)
                .body("chargedAs", equalTo("CREDITS"))
                .body("creditsUsed", equalTo(expectedCredits))
                .body("creditsLeft", equalTo(200 - expectedCredits));
    }

    @Test(description = "R6: Pro users have no daily limit")
    public void proHasNoDailyLimit() {
        Session pro = Accounts.newProUser();
        String sameDay = TestData.ist("2026-12-01T10:00");

        for (int run = 1; run <= 7; run++) {
            RunRequest.as(pro).at(sameDay).send().then()
                    .statusCode(201)
                    .body("freeRunsLeft", nullValue());
        }
        assertThat(Accounts.credits(pro)).isEqualTo(193);
    }

    @Test(description = "R9: a Pro run that needs more credits than left is 402 and charges nothing")
    public void notEnoughCreditsIsRejected() {
        Session pro = Accounts.newProUser();
        Db.setCredits(pro.userId(), 4);

        RunRequest.as(pro).notes(TestData.notesOfLength(5000)).send().then()
                .statusCode(402).body("error.code", equalTo("INSUFFICIENT_CREDITS"));
        assertThat(Accounts.credits(pro)).isEqualTo(4);

        // exactly enough credits is fine
        RunRequest.as(pro).notes(TestData.notesOfLength(4000)).send().then()
                .statusCode(201).body("creditsLeft", equalTo(0));
    }
}
