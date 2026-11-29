package dev.bugseed.bdd;

import dev.bugseed.support.Session;
import dev.bugseed.ui.Browser;
import org.openqa.selenium.WebDriver;

/**
 * What the steps of one scenario share (the user, the browser).
 * Cucumber's PicoContainer creates a new one for every scenario and passes it to
 * each step class through its constructor (dependency injection, like Spring @Autowired).
 */
public class ScenarioState {

    private WebDriver driver;
    public Session session;
    public String email;
    public String password;

    /** Chrome is started only when a step needs it, so API-only scenarios stay fast. */
    public WebDriver driver() {
        if (driver == null) {
            driver = Browser.start();
        }
        return driver;
    }

    public boolean hasBrowser() {
        return driver != null;
    }

    public void closeBrowser() {
        if (driver != null) {
            driver.quit();
            driver = null;
        }
    }
}
