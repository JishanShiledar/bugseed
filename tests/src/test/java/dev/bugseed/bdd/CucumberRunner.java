package dev.bugseed.bdd;

import io.cucumber.testng.AbstractTestNGCucumberTests;
import io.cucumber.testng.CucumberOptions;

/** Runs every .feature file as TestNG tests, one test per scenario. */
@CucumberOptions(
        features = "src/test/resources/features",
        glue = "dev.bugseed.bdd",
        plugin = {"summary", "html:target/cucumber-report.html"})
public class CucumberRunner extends AbstractTestNGCucumberTests {
}
