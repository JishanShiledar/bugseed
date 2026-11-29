package dev.bugseed.support;

import java.util.UUID;

/** Values used across the tests. */
public final class TestData {

    private TestData() {
    }

    public static final String PASSWORD = "Password123";

    /** R13 test cards. */
    public static final String SUCCESS_CARD = "4242424242424242";
    public static final String DECLINED_CARD = "4000000000000002";
    public static final String INVALID_CARD = "1234123412341234";

    public static final String SHORT_NOTES =
            "Riya will send the revised design to the client by 4 Dec. Aman fixes the login bug.";

    /**
     * A new email for every call, so each test owns its user and tests never
     * depend on each other or on the order they run in.
     */
    public static String uniqueEmail(String prefix) {
        return prefix + "-" + UUID.randomUUID().toString().substring(0, 8) + "@test.dev";
    }

    /** Notes of an exact length (R4, R5 boundaries). */
    public static String notesOfLength(int length) {
        return "a".repeat(length);
    }

    /** A moment in IST (UTC+05:30), as the X-Test-Now header expects. Example: ist("2026-12-01T03:00"). */
    public static String ist(String localDateTime) {
        return localDateTime + ":00+05:30";
    }
}
