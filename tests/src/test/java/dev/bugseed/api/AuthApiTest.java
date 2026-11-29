package dev.bugseed.api;

import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.emptyOrNullString;
import static org.hamcrest.Matchers.nullValue;

import dev.bugseed.support.Accounts;
import dev.bugseed.support.Api;
import dev.bugseed.support.TestData;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

/** Accounts: R18 (sign up) and R19 (log in, protected endpoints). */
public class AuthApiTest {

    @Test(description = "R18 R19: a new user can sign up, log in and read their account")
    public void signUpThenLogIn() {
        String email = TestData.uniqueEmail("auth");

        Accounts.signUp(email, TestData.PASSWORD).then()
                .statusCode(201)
                .body("user.email", equalTo(email))
                .body("user.plan", equalTo("FREE"))
                .body("user.credits", equalTo(0))
                .body("user.passwordHash", nullValue());

        String token = Accounts.logIn(email, TestData.PASSWORD).then()
                .statusCode(200)
                .body("token", not(emptyOrNullString()))
                .cookie("session")
                .extract().path("token");

        Api.anonymous().header("Authorization", "Bearer " + token).get("/api/me").then()
                .statusCode(200)
                .body("email", equalTo(email))
                .body("plan", equalTo("FREE"))
                .body("freeRunsLeft", equalTo(5));
    }

    @DataProvider
    public Object[][] invalidSignUps() {
        return new Object[][] {
                {"not-an-email", TestData.PASSWORD},
                {"missing-domain@", TestData.PASSWORD},
                {TestData.uniqueEmail("short"), "Pass123"}, // 7 characters, minimum is 8
        };
    }

    @Test(dataProvider = "invalidSignUps", description = "R18: invalid email or short password is 400")
    public void invalidSignUpIsRejected(String email, String password) {
        Accounts.signUp(email, password).then()
                .statusCode(400)
                .body("error.code", equalTo("VALIDATION_ERROR"));
    }

    @Test(description = "R18: a password of exactly 8 characters is accepted")
    public void eightCharacterPasswordIsAccepted() {
        Accounts.signUp(TestData.uniqueEmail("eight"), "Pass1234").then().statusCode(201);
    }

    @Test(description = "R18: a duplicate email is 409, also in another letter case")
    public void duplicateEmailIsRejected() {
        String email = TestData.uniqueEmail("dup");
        Accounts.signUp(email, TestData.PASSWORD).then().statusCode(201);

        Accounts.signUp(email, TestData.PASSWORD).then()
                .statusCode(409).body("error.code", equalTo("EMAIL_TAKEN"));
        Accounts.signUp(email.toUpperCase(), TestData.PASSWORD).then()
                .statusCode(409).body("error.code", equalTo("EMAIL_TAKEN"));
    }

    @Test(description = "R19: wrong password and unknown email are both 401")
    public void wrongCredentialsAreRejected() {
        String email = TestData.uniqueEmail("creds");
        Accounts.signUp(email, TestData.PASSWORD).then().statusCode(201);

        Accounts.logIn(email, "WrongPassword1").then()
                .statusCode(401).body("error.code", equalTo("INVALID_CREDENTIALS"));
        Accounts.logIn(TestData.uniqueEmail("nobody"), TestData.PASSWORD).then()
                .statusCode(401).body("error.code", equalTo("INVALID_CREDENTIALS"));
    }

    @DataProvider
    public Object[][] protectedEndpoints() {
        return new Object[][] {
                {"GET", "/api/me"},
                {"GET", "/api/runs"},
                {"POST", "/api/runs"},
                {"GET", "/api/runs/export"},
                {"POST", "/api/billing/subscribe"},
                {"POST", "/api/billing/credit-packs"},
                {"POST", "/api/billing/downgrade"},
        };
    }

    @Test(dataProvider = "protectedEndpoints", description = "R19: protected endpoints without a session are 401")
    public void protectedEndpointNeedsSession(String method, String path) {
        Api.anonymous().body("{}").request(method, path).then()
                .statusCode(401).body("error.code", equalTo("UNAUTHORIZED"));

        Api.anonymous().header("Authorization", "Bearer not-a-real-token").body("{}").request(method, path).then()
                .statusCode(401).body("error.code", equalTo("UNAUTHORIZED"));
    }
}
