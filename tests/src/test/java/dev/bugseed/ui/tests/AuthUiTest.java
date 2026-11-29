package dev.bugseed.ui.tests;

import static org.assertj.core.api.Assertions.assertThat;

import dev.bugseed.support.TestData;
import dev.bugseed.ui.BaseUiTest;
import dev.bugseed.ui.pages.AccountPage;
import dev.bugseed.ui.pages.LoginPage;
import dev.bugseed.ui.pages.SignupPage;
import org.testng.annotations.Test;

/** Sign up and log in through the real forms (R18, R19). */
public class AuthUiTest extends BaseUiTest {

    @Test(description = "R18 R19: sign up, log in, and the account page shows the new Free account")
    public void signUpLogInAndSeeAccount() {
        String email = TestData.uniqueEmail("ui");

        new SignupPage(driver).open()
                .signUp(email, TestData.PASSWORD)
                .logIn(email, TestData.PASSWORD);

        AccountPage account = new AccountPage(driver).open();
        assertThat(account.email()).isEqualTo(email);
        assertThat(account.plan()).isEqualTo("FREE");
        assertThat(account.credits()).isEqualTo("0");
    }

    @Test(description = "R19: a wrong password shows an error and stays on the log in page")
    public void wrongPasswordShowsError() {
        String error = new LoginPage(driver).open()
                .logInExpectingError(TestData.uniqueEmail("nobody"), "WrongPassword1");

        assertThat(error).isEqualTo("Wrong email or password.");
        assertThat(driver.getCurrentUrl()).endsWith("/login");
    }

    @Test(description = "R18: a short password shows the server's rule on the sign up page")
    public void shortPasswordShowsError() {
        String error = new SignupPage(driver).open()
                .signUpExpectingError(TestData.uniqueEmail("short"), "Pass123");

        assertThat(error).isEqualTo("Password must be at least 8 characters.");
    }
}
