package dev.bugseed.bdd;

import static org.assertj.core.api.Assertions.assertThat;

import dev.bugseed.support.Accounts;
import dev.bugseed.ui.Browser;
import dev.bugseed.ui.pages.BillingPage;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

/** Steps for upgrade_to_pro.feature (browser). */
public class BillingSteps {

    private final ScenarioState state;
    private String error;

    public BillingSteps(ScenarioState state) {
        this.state = state;
    }

    @Given("a logged-in Free user on the billing page")
    public void freeUserOnBilling() {
        state.session = Accounts.newFreeUser();
        Browser.logIn(state.driver(), state.session);
        new BillingPage(state.driver()).open();
    }

    @When("they pay with the card {string}")
    public void pay(String card) {
        page().enterCard(card).upgrade();
    }

    @When("they try to pay with the card {string}")
    public void tryToPay(String card) {
        error = page().enterCard(card).upgradeExpectingError();
    }

    @Then("the receipt shows {string} plus {string} GST, total {string}")
    public void receipt(String amount, String gst, String total) {
        BillingPage page = page();
        assertThat(page.receiptAmount()).isEqualTo(amount);
        assertThat(page.receiptGst()).isEqualTo(gst);
        assertThat(page.receiptTotal()).isEqualTo(total);
    }

    @Then("they see the billing error {string}")
    public void billingError(String expected) {
        assertThat(error).isEqualTo(expected);
    }

    @Then("the plan is {string} with {int} credits")
    public void plan(String plan, int credits) {
        assertThat(page().plan()).isEqualTo(plan);
        assertThat(page().credits()).isEqualTo(String.valueOf(credits));
    }

    private BillingPage page() {
        return new BillingPage(state.driver());
    }
}
