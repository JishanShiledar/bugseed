package dev.bugseed.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.equalTo;

import dev.bugseed.support.Accounts;
import dev.bugseed.support.RunRequest;
import dev.bugseed.support.Session;
import java.util.ArrayList;
import java.util.List;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

/** R15: history shows 10 runs per page, newest first, none skipped or repeated. */
public class HistoryApiTest {

    @Test(description = "R15: 12 runs over 2 pages, newest first, every run exactly once")
    public void pagesShowEveryRunOnce() {
        Session pro = Accounts.newProUser();
        for (int i = 1; i <= 12; i++) {
            // one minute apart, so "newest first" has one correct order
            String at = String.format("2026-12-05T10:%02d:00+05:30", i);
            RunRequest.as(pro).notes(String.format("run %02d", i)).at(at).send().then().statusCode(201);
        }

        List<String> page1 = RunRequest.history(pro, 1).then()
                .statusCode(200)
                .body("page", equalTo(1))
                .body("pageSize", equalTo(10))
                .body("total", equalTo(12))
                .extract().path("items.notes");
        List<String> page2 = RunRequest.history(pro, 2).then()
                .statusCode(200)
                .extract().path("items.notes");

        assertThat(page1).hasSize(10);
        List<String> allShown = new ArrayList<>(page1);
        allShown.addAll(page2);
        assertThat(allShown).containsExactly(
                "run 12", "run 11", "run 10", "run 09", "run 08", "run 07",
                "run 06", "run 05", "run 04", "run 03", "run 02", "run 01");
    }

    @DataProvider
    public Object[][] badPages() {
        return new Object[][] {{"0"}, {"-1"}, {"abc"}, {"1.5"}};
    }

    @Test(dataProvider = "badPages", description = "R15: a page that is not a whole number 1 or more is 400")
    public void badPageIsRejected(String page) {
        Session user = Accounts.newFreeUser();

        RunRequest.history(user, page).then()
                .statusCode(400).body("error.code", equalTo("VALIDATION_ERROR"));
    }
}
