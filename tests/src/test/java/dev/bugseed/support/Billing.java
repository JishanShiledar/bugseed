package dev.bugseed.support;

import io.restassured.response.Response;
import java.util.Map;

/** Billing endpoints (R3, R11, R13, R14). */
public final class Billing {

    private Billing() {
    }

    public static Response subscribe(Session session, String cardNumber) {
        return Api.as(session).body(Map.of("cardNumber", cardNumber)).post("/api/billing/subscribe");
    }

    public static Response buyPack(Session session, String packId, String cardNumber) {
        return Api.as(session)
                .body(Map.of("packId", packId, "cardNumber", cardNumber))
                .post("/api/billing/credit-packs");
    }

    public static Response downgrade(Session session) {
        return Api.as(session).post("/api/billing/downgrade");
    }

    public static Response exportCsv(Session session) {
        return Api.as(session).get("/api/runs/export");
    }
}
