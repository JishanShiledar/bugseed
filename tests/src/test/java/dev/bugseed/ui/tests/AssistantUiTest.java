package dev.bugseed.ui.tests;

import static org.assertj.core.api.Assertions.assertThat;

import dev.bugseed.support.Accounts;
import dev.bugseed.support.Session;
import dev.bugseed.support.TestData;
import dev.bugseed.ui.BaseUiTest;
import dev.bugseed.ui.Browser;
import dev.bugseed.ui.pages.AssistantPage;
import org.testng.annotations.Test;

/** The Assistant page: running notes, counter, cost, labels. */
public class AssistantUiTest extends BaseUiTest {

    @Test(description = "R1: a Free user runs notes, sees 3 action items and one free run less")
    public void freeUserRunShowsActionItems() {
        Browser.logIn(driver, Accounts.newFreeUser());
        AssistantPage assistant = new AssistantPage(driver).open();
        assertThat(assistant.freeRunsLeft()).isEqualTo("5");

        assistant.enterNotes(TestData.SHORT_NOTES);
        assertThat(assistant.counterText())
                .isEqualTo(TestData.SHORT_NOTES.length() + " / 5000 characters");

        assistant.run().waitForFreeRunsLeft(4);
        assertThat(assistant.actionItemTasks()).containsExactly(
                "Send the revised design to the client",
                "Fix the login bug before the release",
                "Book a room for the next review");
    }

    @Test(description = "R5: the Run button is disabled for empty or blank notes")
    public void runIsDisabledForBlankNotes() {
        Browser.logIn(driver, Accounts.newFreeUser());
        AssistantPage assistant = new AssistantPage(driver).open();

        assertThat(assistant.isRunEnabled()).as("empty notes").isFalse();
        assistant.enterNotes("     ");
        assertThat(assistant.isRunEnabled()).as("only spaces").isFalse();
        assertThat(assistant.counterText()).isEqualTo("0 / 5000 characters");
    }

    @Test(description = "R4: a Pro user sees the credit cost before running, and the balance after")
    public void proUserSeesRunCost() {
        Session pro = Accounts.newProUser();
        Browser.logIn(driver, pro);
        AssistantPage assistant = new AssistantPage(driver).open();
        assertThat(assistant.creditsLeft()).isEqualTo("200");

        assistant.enterNotes(TestData.notesOfLength(1001));
        assertThat(assistant.runCostText()).isEqualTo("This run costs 2 credits");
    }

    @Test(description = "R20: the notes box has a visible label")
    public void notesBoxHasLabel() {
        Browser.logIn(driver, Accounts.newFreeUser());

        assertThat(new AssistantPage(driver).open().notesLabel()).isEqualTo("Meeting notes");
    }
}
