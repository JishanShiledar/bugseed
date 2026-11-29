package dev.bugseed.ui.tests;

import static org.assertj.core.api.Assertions.assertThat;

import dev.bugseed.support.Accounts;
import dev.bugseed.support.RunRequest;
import dev.bugseed.support.Session;
import dev.bugseed.ui.BaseUiTest;
import dev.bugseed.ui.Browser;
import dev.bugseed.ui.pages.HistoryPage;
import org.testng.annotations.Test;

/** The Usage history page: plain-text notes (R16), pages (R15), export button (R17). */
public class HistoryUiTest extends BaseUiTest {

    // An <img> with a broken src runs its onerror code when inserted as HTML.
    // (A <script> tag inserted through innerHTML never runs, so it would not prove anything.)
    private static final String XSS_PAYLOAD = "<img src=x onerror=\"window.bugseedXss=1\"> Sync at 5";

    @Test(description = "R16: HTML in notes is shown as plain text and never executed")
    public void notesAreShownAsPlainText() {
        Session user = Accounts.newFreeUser();
        RunRequest.as(user).notes(XSS_PAYLOAD).send().then().statusCode(201);
        Browser.logIn(driver, user);

        HistoryPage history = new HistoryPage(driver).open();

        assertThat(history.notesShown()).containsExactly(XSS_PAYLOAD);
        assertThat(history.elementsInsideNotes()).as("HTML elements created from notes").isZero();
        assertThat(history.pageVariable("bugseedXss")).as("script from notes ran").isNull();
    }

    @Test(description = "R16: HTML tags in notes (bold, links) appear as typed, not as formatting")
    public void markupInNotesIsNotRendered() {
        String notes = "<b>Q4</b> plan, see <a href=\"https://example.com\">this link</a>";
        Session user = Accounts.newFreeUser();
        RunRequest.as(user).notes(notes).send().then().statusCode(201);
        Browser.logIn(driver, user);

        HistoryPage history = new HistoryPage(driver).open();

        assertThat(history.notesShown()).containsExactly(notes);
        assertThat(history.elementsInsideNotes()).as("HTML elements created from notes").isZero();
    }

    @Test(description = "R15: the second page shows the runs the first page did not")
    public void secondPageShowsTheRest() {
        Session pro = Accounts.newProUser();
        for (int i = 1; i <= 12; i++) {
            String at = String.format("2026-12-06T09:%02d:00+05:30", i);
            RunRequest.as(pro).notes(String.format("ui run %02d", i)).at(at).send().then().statusCode(201);
        }
        Browser.logIn(driver, pro);

        HistoryPage history = new HistoryPage(driver).open();
        assertThat(history.pageIndicator()).isEqualTo("Page 1 of 2");
        assertThat(history.notesShown()).hasSize(10).startsWith("ui run 12").endsWith("ui run 03");

        history.nextPage();
        assertThat(history.pageIndicator()).isEqualTo("Page 2 of 2");
        assertThat(history.notesShown()).containsExactly("ui run 02", "ui run 01");
    }

    @Test(description = "R17: only Pro users see the Export CSV button")
    public void exportButtonIsProOnly() {
        Browser.logIn(driver, Accounts.newFreeUser());
        HistoryPage free = new HistoryPage(driver).open();
        assertThat(free.hasExportButton()).isFalse();
        assertThat(free.showsProOnlyMessage()).isTrue();

        Browser.logIn(driver, Accounts.newProUser()); // replaces the session cookie
        HistoryPage pro = new HistoryPage(driver).open();
        assertThat(pro.hasExportButton()).isTrue();
    }
}
