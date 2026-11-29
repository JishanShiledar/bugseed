package dev.bugseed.support;

import static org.hamcrest.Matchers.equalTo;

import io.restassured.response.Response;
import java.util.Map;

/**
 * Creates test users through the public API, the same way a real user would.
 * These are setup steps, not checks: if one fails, the test stops with a clear message.
 */
public final class Accounts {

    private Accounts() {
    }

    public static Response signUp(String email, String password) {
        return Api.anonymous()
                .body(Map.of("email", email, "password", password))
                .post("/api/auth/signup");
    }

    public static Response logIn(String email, String password) {
        return Api.anonymous()
                .body(Map.of("email", email, "password", password))
                .post("/api/auth/login");
    }

    /** A new user on the Free plan, logged in. */
    public static Session newFreeUser() {
        String email = TestData.uniqueEmail("free");
        signUp(email, TestData.PASSWORD).then().statusCode(201);
        Response login = logIn(email, TestData.PASSWORD);
        login.then().statusCode(200);
        return new Session(
                login.path("user.id"), email, TestData.PASSWORD, login.path("token"));
    }

    /** A new user who paid for Pro with the success card (R3): Pro plan, 200 credits. */
    public static Session newProUser() {
        Session session = newFreeUser();
        Billing.subscribe(session, TestData.SUCCESS_CARD)
                .then().statusCode(200).body("user.plan", equalTo("PRO"));
        return session;
    }

    /** GET /api/me */
    public static Response me(Session session) {
        return Api.as(session).get("/api/me");
    }

    public static int credits(Session session) {
        return me(session).then().statusCode(200).extract().path("credits");
    }
}
