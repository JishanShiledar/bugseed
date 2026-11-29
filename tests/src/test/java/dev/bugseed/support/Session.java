package dev.bugseed.support;

/** A logged-in test user: who they are and the token the API gave them. */
public record Session(String userId, String email, String password, String token) {
}
