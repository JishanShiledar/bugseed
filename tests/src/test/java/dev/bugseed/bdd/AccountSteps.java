package dev.bugseed.bdd;

import static org.assertj.core.api.Assertions.assertThat;

import dev.bugseed.support.TestData;
import dev.bugseed.ui.pages.AssistantPage;
import dev.bugseed.ui.pages.LoginPage;
import dev.bugseed.ui.pages.SignupPage;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

/** Steps for signup_to_first_run.feature (browser). */
public class AccountSteps {

    private final ScenarioState state;

    public AccountSteps(ScenarioState state) {
        this.state = state;
    }

    @Given("a new visitor opens the sign up page")
    public void openSignUp() {
        new SignupPage(state.driver()).open();
    }

    @When("they sign up with a new email and the password {string}")
    public void signUp(String password) {
        state.email = TestData.uniqueEmail("bdd");
        state.password = password;
        new SignupPage(state.driver()).signUp(state.email, password);
    }

    @When("they log in with the same details")
    public void logIn() {
        new LoginPage(state.driver()).logIn(state.email, state.password);
    }

    @Then("the assistant shows {int} free runs left today")
    public void freeRunsLeft(int expected) {
        new AssistantPage(state.driver()).waitUntilLoaded().waitForFreeRunsLeft(expected);
    }

    @When("they run the assistant with the notes {string}")
    public void runAssistant(String notes) {
        new AssistantPage(state.driver()).enterNotes(notes).run();
    }

    @Then("they see {int} action items")
    public void actionItems(int expected) {
        assertThat(new AssistantPage(state.driver()).actionItemTasks()).hasSize(expected);
    }
}
