package dev.bugseed.bdd;

import static org.hamcrest.Matchers.equalTo;

import dev.bugseed.support.Accounts;
import dev.bugseed.support.RunRequest;
import dev.bugseed.support.TestData;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

/** Steps for free_daily_limit.feature (API only, no browser). */
public class FreeLimitSteps {

    private final ScenarioState state;

    public FreeLimitSteps(ScenarioState state) {
        this.state = state;
    }

    @Given("a Free user")
    public void freeUser() {
        state.session = Accounts.newFreeUser();
    }

    @When("they make {int} runs at {string} IST")
    public void makeRuns(int count, String when) {
        for (int run = 1; run <= count; run++) {
            RunRequest.as(state.session).at(ist(when)).send().then().statusCode(201);
        }
    }

    @Then("a run at {string} IST is refused with status {int} and code {string}")
    public void runRefused(String when, int status, String code) {
        RunRequest.as(state.session).at(ist(when)).send().then()
                .statusCode(status)
                .body("error.code", equalTo(code));
    }

    @Then("a run at {string} IST succeeds with {int} free runs left")
    public void runSucceeds(String when, int freeRunsLeft) {
        RunRequest.as(state.session).at(ist(when)).send().then()
                .statusCode(201)
                .body("freeRunsLeft", equalTo(freeRunsLeft));
    }

    /** "2026-12-10 09:00" -> "2026-12-10T09:00:00+05:30" */
    private static String ist(String when) {
        return TestData.ist(when.replace(' ', 'T'));
    }
}
