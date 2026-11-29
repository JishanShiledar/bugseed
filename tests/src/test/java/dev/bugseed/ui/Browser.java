package dev.bugseed.ui;

import dev.bugseed.support.Config;
import dev.bugseed.support.Session;
import java.time.Duration;
import org.openqa.selenium.Cookie;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;

/**
 * Starts Chrome and prepares it for a test.
 * Selenium Manager (built into Selenium 4) downloads the matching chromedriver by itself.
 */
public final class Browser {

    private Browser() {
    }

    /** A new Chrome on the NoteMind home page, with the seeded bug cookie set when a bug is active. */
    public static WebDriver start() {
        ChromeOptions options = new ChromeOptions();
        if (Config.headless()) {
            options.addArguments("--headless=new");
        }
        options.addArguments("--window-size=1366,900", "--disable-dev-shm-usage", "--no-sandbox");

        WebDriver driver = new ChromeDriver(options);
        driver.manage().timeouts().pageLoadTimeout(Duration.ofSeconds(30));

        // Cookies can only be added for the site that is open, so open it first.
        driver.get(Config.baseUrl() + "/");
        Config.bug().ifPresent(bug -> driver.manage().addCookie(new Cookie("bug", bug, "/")));
        return driver;
    }

    /**
     * Logs the browser in without the login form: puts the API session token into the
     * same httpOnly cookie the login endpoint sets. Used by tests that are not about logging in.
     */
    public static void logIn(WebDriver driver, Session session) {
        driver.manage().addCookie(new Cookie.Builder("session", session.token())
                .path("/")
                .isHttpOnly(true)
                .sameSite("Lax")
                .build());
    }
}
