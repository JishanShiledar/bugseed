package dev.bugseed.ui.pages;

import java.util.List;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;

/** /assistant: notes box, counter, Run button, action items, free runs or credits left. */
public class AssistantPage extends BasePage {

    private static final By NOTES = testId("notes-input");
    private static final By NOTES_LABEL = By.cssSelector("label[for='notes']");
    private static final By COUNTER = testId("char-counter");
    private static final By RUN = testId("run-button");
    private static final By FREE_RUNS_LEFT = testId("free-runs-left");
    private static final By CREDITS_LEFT = testId("credits-left");
    private static final By RUN_COST = testId("run-cost");
    private static final By RESULT = testId("result");
    private static final By ITEM_TASK = testId("action-item-task");

    public AssistantPage(WebDriver driver) {
        super(driver);
    }

    public AssistantPage open() {
        openPath("/assistant");
        return waitUntilLoaded();
    }

    /** The page has loaded the account when the free runs or credits balance is shown. */
    public AssistantPage waitUntilLoaded() {
        wait.until(ExpectedConditions.or(
                ExpectedConditions.visibilityOfElementLocated(FREE_RUNS_LEFT),
                ExpectedConditions.visibilityOfElementLocated(CREDITS_LEFT)));
        return this;
    }

    public AssistantPage enterNotes(String notes) {
        type(NOTES, notes);
        return this;
    }

    /** Clicks Run and waits for the action items. */
    public AssistantPage run() {
        click(RUN);
        visible(RESULT);
        return this;
    }

    public List<String> actionItemTasks() {
        return texts(ITEM_TASK);
    }

    public String freeRunsLeft() {
        return textOf(FREE_RUNS_LEFT);
    }

    /** Waits until the free runs counter shows the expected value (it updates after a run). */
    public AssistantPage waitForFreeRunsLeft(int expected) {
        wait.until(ExpectedConditions.textToBe(FREE_RUNS_LEFT, String.valueOf(expected)));
        return this;
    }

    public String creditsLeft() {
        return textOf(CREDITS_LEFT);
    }

    public String counterText() {
        return textOf(COUNTER);
    }

    public String runCostText() {
        return textOf(RUN_COST);
    }

    public boolean isRunEnabled() {
        return visible(RUN).isEnabled();
    }

    /** The visible label linked to the notes box, or null when there is none (R20). */
    public String notesLabel() {
        return isPresent(NOTES_LABEL) ? textOf(NOTES_LABEL) : null;
    }
}
