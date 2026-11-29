package dev.bugseed.ui.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

/** /login */
public class LoginPage extends BasePage {

    private static final By EMAIL = testId("email-input");
    private static final By PASSWORD = testId("password-input");
    private static final By SUBMIT = testId("login-button");
    private static final By ERROR = testId("form-error");

    public LoginPage(WebDriver driver) {
        super(driver);
    }

    public LoginPage open() {
        openPath("/login");
        visible(EMAIL);
        return this;
    }

    /** Logs in; the app then opens the assistant. */
    public AssistantPage logIn(String email, String password) {
        fill(email, password);
        waitForPath("/assistant");
        return new AssistantPage(driver).waitUntilLoaded();
    }

    public String logInExpectingError(String email, String password) {
        fill(email, password);
        return textOf(ERROR);
    }

    private void fill(String email, String password) {
        visible(EMAIL);
        type(EMAIL, email);
        type(PASSWORD, password);
        click(SUBMIT);
    }
}
