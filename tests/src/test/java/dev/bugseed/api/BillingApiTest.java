package dev.bugseed.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.equalTo;

import dev.bugseed.support.Accounts;
import dev.bugseed.support.Billing;
import dev.bugseed.support.Db;
import dev.bugseed.support.Session;
import dev.bugseed.support.TestData;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

/** Billing: R3 (Pro price), R11 (credit packs), R12 (GST in paise), R13 (test cards). */
public class BillingApiTest {

    @Test(description = "R3 R12: Pro costs 29900 + 5382 GST = 35282 paise and adds 200 credits")
    public void subscribeChargesProPriceWithGst() {
        Session user = Accounts.newFreeUser();

        Billing.subscribe(user, "4242 4242 4242 4242").then() // spaces are allowed
                .statusCode(200)
                .body("payment.type", equalTo("SUBSCRIPTION"))
                .body("payment.status", equalTo("SUCCEEDED"))
                .body("payment.amountPaise", equalTo(29900))
                .body("payment.gstPaise", equalTo(5382))
                .body("payment.totalPaise", equalTo(35282))
                .body("payment.cardLast4", equalTo("4242"))
                .body("user.plan", equalTo("PRO"))
                .body("user.credits", equalTo(200));
    }

    @DataProvider
    public Object[][] creditPacks() {
        return new Object[][] {
                // packId, amount, GST, total (all paise), credits added
                {"PACK_100", 19900, 3582, 23482, 100},
                {"PACK_500", 49900, 8982, 58882, 500},
        };
    }

    @Test(dataProvider = "creditPacks", description = "R11 R12: credit pack prices with 18% GST to the paisa")
    public void creditPackPricesIncludeGst(String packId, int amount, int gst, int total, int credits) {
        Session pro = Accounts.newProUser();

        Billing.buyPack(pro, packId, TestData.SUCCESS_CARD).then()
                .statusCode(200)
                .body("payment.type", equalTo("CREDIT_PACK"))
                .body("payment.amountPaise", equalTo(amount))
                .body("payment.gstPaise", equalTo(gst))
                .body("payment.totalPaise", equalTo(total))
                .body("user.credits", equalTo(200 + credits));
    }

    @Test(description = "R13: the declined card is 402 and nothing is charged or granted")
    public void declinedCardGrantsNothing() {
        Session user = Accounts.newFreeUser();

        Billing.subscribe(user, TestData.DECLINED_CARD).then()
                .statusCode(402).body("error.code", equalTo("CARD_DECLINED"));

        Accounts.me(user).then().body("plan", equalTo("FREE")).body("credits", equalTo(0));
        assertThat(Db.paymentCount(user.userId(), "SUCCEEDED")).isZero();
    }

    @Test(description = "R13: a declined credit pack adds no credits")
    public void declinedPackAddsNoCredits() {
        Session pro = Accounts.newProUser();

        Billing.buyPack(pro, "PACK_100", TestData.DECLINED_CARD).then()
                .statusCode(402).body("error.code", equalTo("CARD_DECLINED"));

        assertThat(Accounts.credits(pro)).isEqualTo(200);
    }

    @Test(description = "R13: any other card number is 400")
    public void unknownCardIsRejected() {
        Session user = Accounts.newFreeUser();

        Billing.subscribe(user, TestData.INVALID_CARD).then()
                .statusCode(400).body("error.code", equalTo("INVALID_CARD"));
        Accounts.me(user).then().body("plan", equalTo("FREE"));
    }

    @Test(description = "R11: credit packs are Pro only (403 for Free users)")
    public void creditPacksNeedPro() {
        Session user = Accounts.newFreeUser();

        Billing.buyPack(user, "PACK_100", TestData.SUCCESS_CARD).then()
                .statusCode(403).body("error.code", equalTo("PRO_REQUIRED"));
        assertThat(Accounts.credits(user)).isZero();
    }
}
