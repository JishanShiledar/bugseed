package dev.bugseed.ui.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

/** /account: email, plan, credits, free runs left. */
public class AccountPage extends BasePage {

    private static final By EMAIL = testId("account-email");
    private static final By PLAN = testId("account-plan");
    private static final By CREDITS = testId("account-credits");

    public AccountPage(WebDriver driver) {
        super(driver);
    }

    public AccountPage open() {
        openPath("/account");
        visible(EMAIL);
        return this;
    }

    public String email() {
        return textOf(EMAIL);
    }

    public String plan() {
        return textOf(PLAN);
    }

    public String credits() {
        return textOf(CREDITS);
    }
}
