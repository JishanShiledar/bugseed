package dev.bugseed.support;

import io.restassured.RestAssured;
import org.testng.ISuite;
import org.testng.ISuiteListener;

/**
 * Runs once before the whole suite (registered in testng.xml):
 * waits until the app and database answer, then resets the data (spec section 7).
 */
public class SuiteSetup implements ISuiteListener {

    private static final int MAX_WAIT_SECONDS = 60;

    @Override
    public void onStart(ISuite suite) {
        waitForHealthyApp();
        RestAssured.given().baseUri(Config.baseUrl())
                .post("/api/test/reset")
                .then().statusCode(200);
        System.out.println("[BugSeed] " + Config.baseUrl() + " is up, data reset. Active bug: "
                + Config.bug().orElse("none"));
    }

    private static void waitForHealthyApp() {
        long deadline = System.currentTimeMillis() + MAX_WAIT_SECONDS * 1000L;
        while (System.currentTimeMillis() < deadline) {
            try {
                if (RestAssured.given().baseUri(Config.baseUrl()).get("/api/health").statusCode() == 200) {
                    return;
                }
            } catch (Exception notUpYet) {
                // connection refused: the app is still starting
            }
            pause();
        }
        throw new IllegalStateException(
                "NoteMind is not healthy at " + Config.baseUrl() + "/api/health after " + MAX_WAIT_SECONDS + " s");
    }

    private static void pause() {
        try {
            Thread.sleep(1000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
