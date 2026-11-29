package dev.bugseed.a11y;

import static org.assertj.core.api.Assertions.assertThat;

import com.deque.html.axecore.results.Results;
import com.deque.html.axecore.results.Rule;
import com.deque.html.axecore.selenium.AxeBuilder;
import dev.bugseed.support.Accounts;
import dev.bugseed.support.Config;
import dev.bugseed.ui.BaseUiTest;
import dev.bugseed.ui.Browser;
import io.qameta.allure.Allure;
import java.time.Duration;
import java.util.List;
import java.util.stream.Collectors;
import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

/**
 * R20: every page passes an axe-core scan for WCAG 2.1 A and AA.
 * axe is the engine behind most accessibility tools; it checks labels, contrast,
 * headings, ARIA use and more, directly in the page Selenium has open.
 */
public class AccessibilityTest extends BaseUiTest {

    private static final List<String> WCAG_21_AA = List.of("wcag2a", "wcag2aa", "wcag21a", "wcag21aa");

    @DataProvider
    public Object[][] pages() {
        return new Object[][] {
                // path, needs login, element that shows the page has finished loading
                {"/", false, "home-signup-link"},
                {"/signup", false, "signup-form"},
                {"/login", false, "login-form"},
                {"/assistant", true, "free-runs-left"},
                {"/history", true, "history-empty"},
                {"/billing", true, "card-number-input"},
                {"/account", true, "account-email"},
                {"/lab", true, "active-bug"},
        };
    }

    @Test(dataProvider = "pages", description = "R20: the page has no WCAG 2.1 AA violations")
    public void pageHasNoViolations(String path, boolean needsLogin, String readyTestId) {
        if (needsLogin) {
            Browser.logIn(driver, Accounts.newFreeUser());
        }
        driver.get(Config.baseUrl() + path);
        new WebDriverWait(driver, Duration.ofSeconds(10)).until(ExpectedConditions.visibilityOfElementLocated(
                By.cssSelector("[data-testid='" + readyTestId + "']")));

        Results results = new AxeBuilder().withTags(WCAG_21_AA).analyze(driver);

        String report = describe(results.getViolations());
        if (!report.isEmpty()) {
            Allure.attachment("axe violations on " + path, report);
        }
        assertThat(results.getViolations()).as("axe violations on %s:%n%s", path, report).isEmpty();
    }

    /** One readable line per violation, with the elements it was found on. */
    private static String describe(List<Rule> violations) {
        return violations.stream()
                .map(rule -> "- " + rule.getId() + " (" + rule.getImpact() + "): " + rule.getHelp()
                        + " -> " + rule.getNodes().stream()
                                .map(node -> String.valueOf(node.getTarget()))
                                .collect(Collectors.joining(", ")))
                .collect(Collectors.joining(System.lineSeparator()));
    }
}
