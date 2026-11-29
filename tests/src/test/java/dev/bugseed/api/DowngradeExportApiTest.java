package dev.bugseed.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.startsWith;

import dev.bugseed.support.Accounts;
import dev.bugseed.support.Billing;
import dev.bugseed.support.RunRequest;
import dev.bugseed.support.Session;
import dev.bugseed.support.TestData;
import java.util.List;
import org.testng.annotations.Test;

/** Downgrade and CSV export: R14 (downgrade is immediate, credits kept) and R17 (export is Pro only). */
public class DowngradeExportApiTest {

    @Test(description = "R17: Pro users export history as CSV with the documented columns")
    public void proUserExportsCsv() {
        Session pro = Accounts.newProUser();
        RunRequest.as(pro).notes("Team said \"ship it\", then lunch").send().then().statusCode(201);

        String csv = Billing.exportCsv(pro).then()
                .statusCode(200)
                .contentType(startsWith("text/csv"))
                .extract().asString();

        List<String> lines = csv.lines().toList();
        assertThat(lines.get(0)).isEqualTo("created_at,status,charged_as,credits_used,notes");
        assertThat(lines).hasSize(2);
        // quotes inside notes are doubled, so the columns stay intact
        assertThat(lines.get(1)).endsWith(",\"SUCCESS\",\"CREDITS\",\"1\",\"Team said \"\"ship it\"\", then lunch\"");
    }

    @Test(description = "R17: Free users get 403 PRO_REQUIRED on export")
    public void freeUserCannotExport() {
        Session user = Accounts.newFreeUser();

        Billing.exportCsv(user).then()
                .statusCode(403).body("error.code", equalTo("PRO_REQUIRED"));
    }

    @Test(description = "R14 R17: after downgrade Pro features stop at once, credits stay for the next upgrade")
    public void downgradeIsImmediateAndKeepsCredits() {
        Session pro = Accounts.newProUser();
        RunRequest.as(pro).send().then().statusCode(201).body("creditsLeft", equalTo(199));

        Billing.downgrade(pro).then()
                .statusCode(200)
                .body("user.plan", equalTo("FREE"))
                .body("user.credits", equalTo(199));

        // Pro-only features are blocked right away
        Billing.exportCsv(pro).then().statusCode(403).body("error.code", equalTo("PRO_REQUIRED"));
        Billing.buyPack(pro, "PACK_100", TestData.SUCCESS_CARD).then().statusCode(403);

        // runs now use the free plan, the kept credits are not spent
        RunRequest.as(pro).send().then()
                .statusCode(201)
                .body("chargedAs", equalTo("FREE"))
                .body("creditsLeft", equalTo(199));

        // upgrading again adds 200 to the kept 199
        Billing.subscribe(pro, TestData.SUCCESS_CARD).then()
                .statusCode(200).body("user.credits", equalTo(399));
    }
}
