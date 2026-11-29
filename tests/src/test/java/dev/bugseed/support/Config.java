package dev.bugseed.support;

import java.util.Optional;

/**
 * Settings for one test run. Each value comes from a -D system property first,
 * then an environment variable, then a default that works on a local machine.
 *
 * <pre>
 *   mvn test -DbaseUrl=http://localhost:3000 -Dbug=GST_ROUNDING -Dheadless=false
 * </pre>
 */
public final class Config {

    private Config() {
    }

    /** Where NoteMind runs. */
    public static String baseUrl() {
        return value("baseUrl", "BASE_URL", "http://localhost:3000").replaceAll("/+$", "");
    }

    /**
     * The seeded bug to switch on for this run (spec section 8), or empty for the correct app.
     * Every API request and every browser session sends it as the cookie {@code bug=<ID>}.
     */
    public static Optional<String> bug() {
        String bug = value("bug", "BUG", "").trim();
        return bug.isEmpty() ? Optional.empty() : Optional.of(bug);
    }

    /** Run Chrome without a window (default). Use -Dheadless=false to watch the tests. */
    public static boolean headless() {
        return Boolean.parseBoolean(value("headless", "HEADLESS", "true"));
    }

    /** Test database (docker-compose.yml locally, a Postgres service in CI). */
    public static String dbUrl() {
        return value("dbUrl", "DB_URL", "jdbc:postgresql://localhost:5434/notemind");
    }

    public static String dbUser() {
        return value("dbUser", "DB_USER", "bugseed");
    }

    public static String dbPassword() {
        return value("dbPassword", "DB_PASSWORD", "bugseed");
    }

    private static String value(String property, String envVariable, String fallback) {
        String fromProperty = System.getProperty(property);
        if (fromProperty != null && !fromProperty.isBlank()) {
            return fromProperty;
        }
        String fromEnv = System.getenv(envVariable);
        if (fromEnv != null && !fromEnv.isBlank()) {
            return fromEnv;
        }
        return fallback;
    }
}
