package dev.bugseed.bdd;

import dev.bugseed.ui.BaseUiTest;
import io.cucumber.java.After;
import io.cucumber.java.Scenario;

/** Runs after every scenario: screenshot on failure, then close the browser. */
public class Hooks {

    private final ScenarioState state;

    public Hooks(ScenarioState state) {
        this.state = state;
    }

    @After
    public void closeBrowser(Scenario scenario) {
        if (scenario.isFailed() && state.hasBrowser()) {
            BaseUiTest.attachScreenshot(state.driver(), "Screenshot at failure: " + scenario.getName());
        }
        state.closeBrowser();
    }
}
