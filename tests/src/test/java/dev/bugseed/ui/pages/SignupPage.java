package dev.bugseed.ui.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

/** /signup */
public class SignupPage extends BasePage {

    private static final By EMAIL = testId("email-input");
    private static final By PASSWORD = testId("password-input");
    private static final By SUBMIT = testId("signup-button");
    private static final By ERROR = testId("form-error");

    public SignupPage(WebDriver driver) {
        super(driver);
    }

    public SignupPage open() {
        openPath("/signup");
        visible(EMAIL);
        return this;
    }

    /** Signs up; the app then sends the user to the log in page. */
    public LoginPage signUp(String email, String password) {
        fill(email, password);
        waitForPath("/login");
        return new LoginPage(driver);
    }

    public String signUpExpectingError(String email, String password) {
        fill(email, password);
        return textOf(ERROR);
    }

    private void fill(String email, String password) {
        type(EMAIL, email);
        type(PASSWORD, password);
        click(SUBMIT);
    }
}
