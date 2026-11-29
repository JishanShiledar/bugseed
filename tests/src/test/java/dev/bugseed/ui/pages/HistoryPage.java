package dev.bugseed.ui.pages;

import java.util.List;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;

/** /history: runs table, 10 per page, Export CSV for Pro. */
public class HistoryPage extends BasePage {

    private static final By TABLE = testId("history-table");
    private static final By EMPTY = testId("history-empty");
    private static final By NOTES_CELL = testId("history-notes");
    private static final By EXPORT_BUTTON = testId("export-csv-button");
    private static final By PRO_ONLY_MESSAGE = testId("export-pro-only");
    private static final By PAGE_INDICATOR = testId("page-indicator");
    private static final By NEXT_PAGE = testId("next-page");

    public HistoryPage(WebDriver driver) {
        super(driver);
    }

    /** Opens the page and waits for the table (or the "No runs yet" text) and the plan-based export area. */
    public HistoryPage open() {
        openPath("/history");
        wait.until(ExpectedConditions.or(
                ExpectedConditions.visibilityOfElementLocated(TABLE),
                ExpectedConditions.visibilityOfElementLocated(EMPTY)));
        wait.until(ExpectedConditions.or(
                ExpectedConditions.visibilityOfElementLocated(EXPORT_BUTTON),
                ExpectedConditions.visibilityOfElementLocated(PRO_ONLY_MESSAGE)));
        return this;
    }

    /** The notes column exactly as the user sees it. */
    public List<String> notesShown() {
        return texts(NOTES_CELL);
    }

    /** Number of real HTML elements inside the notes cells (0 when notes are plain text, R16). */
    public long elementsInsideNotes() {
        return driver.findElements(NOTES_CELL).stream()
                .mapToLong(cell -> cell.findElements(By.xpath("./*")).size())
                .sum();
    }

    /** Reads a global variable that an injected script would set (null when no script ran). */
    public Object pageVariable(String name) {
        return ((JavascriptExecutor) driver).executeScript("return window['" + name + "'] ?? null;");
    }

    public boolean hasExportButton() {
        return isPresent(EXPORT_BUTTON);
    }

    public boolean showsProOnlyMessage() {
        return isPresent(PRO_ONLY_MESSAGE);
    }

    public String pageIndicator() {
        return textOf(PAGE_INDICATOR);
    }

    public HistoryPage nextPage() {
        String before = pageIndicator();
        click(NEXT_PAGE);
        wait.until(ExpectedConditions.not(ExpectedConditions.textToBe(PAGE_INDICATOR, before)));
        return this;
    }
}
