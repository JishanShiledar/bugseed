package dev.bugseed.support;

import io.qameta.allure.restassured.AllureRestAssured;
import io.restassured.RestAssured;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;

/**
 * Entry point for every API call in the suite.
 * Each request gets the base URL, JSON content type, the Allure filter (request and
 * response are attached to the report) and, in a mutation run, the seeded bug cookie.
 */
public final class Api {

    private Api() {
    }

    /** A request without a session (sign up, log in, 401 checks). */
    public static RequestSpecification anonymous() {
        RequestSpecBuilder spec = new RequestSpecBuilder()
                .setBaseUri(Config.baseUrl())
                .setContentType(ContentType.JSON)
                .addFilter(new AllureRestAssured());
        Config.bug().ifPresent(bug -> spec.addCookie("bug", bug));
        return RestAssured.given().spec(spec.build());
    }

    /** A request as a logged-in user (spec section 4: Authorization: Bearer token). */
    public static RequestSpecification as(Session session) {
        return anonymous().header("Authorization", "Bearer " + session.token());
    }
}
