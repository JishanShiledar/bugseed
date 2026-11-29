package dev.bugseed.ui.tests;

import static org.assertj.core.api.Assertions.assertThat;

import dev.bugseed.support.Accounts;
import dev.bugseed.support.Config;
import dev.bugseed.support.TestData;
import dev.bugseed.ui.BaseUiTest;
import dev.bugseed.ui.Browser;
import dev.bugseed.ui.pages.BillingPage;
import dev.bugseed.ui.pages.HistoryPage;
import org.testng.annotations.Test;

/** The Billing page: upgrade receipt with GST (R3, R12), declined card (R13), downgrade (R14). */
public class BillingUiTest extends BaseUiTest {

    @Test(description = "R3 R12: upgrading shows a receipt of ₹299.00 + ₹53.82 GST = ₹352.82")
    public void upgradeShowsReceiptWithGst() {
        Browser.logIn(driver, Accounts.newFreeUser());

        BillingPage billing = new BillingPage(driver).open()
                .enterCard("4242 4242 4242 4242")
                .upgrade();

        assertThat(billing.receiptAmount()).isEqualTo("₹299.00");
        assertThat(billing.receiptGst()).isEqualTo("₹53.82");
        assertThat(billing.receiptTotal()).isEqualTo("₹352.82");
        assertThat(billing.plan()).isEqualTo("PRO");
        assertThat(billing.credits()).isEqualTo("200");
    }

    @Test(description = "R13: a declined card shows an error and the plan stays Free")
    public void declinedCardShowsError() {
        Browser.logIn(driver, Accounts.newFreeUser());

        BillingPage billing = new BillingPage(driver).open().enterCard(TestData.DECLINED_CARD);
        String error = billing.upgradeExpectingError();

        assertThat(error).isEqualTo("Your card was declined. You were not charged.");
        assertThat(billing.plan()).isEqualTo("FREE");
        assertThat(billing.canUpgrade()).isTrue();
    }

    @Test(description = "R14 R17: after downgrading on the billing page, CSV export is blocked at once")
    public void downgradeBlocksExportAtOnce() {
        Browser.logIn(driver, Accounts.newProUser());

        BillingPage billing = new BillingPage(driver).open().downgrade();
        assertThat(billing.plan()).isEqualTo("FREE");
        assertThat(billing.credits()).as("credits are kept").isEqualTo("200");

        assertThat(new HistoryPage(driver).open().showsProOnlyMessage()).isTrue();

        // Open the export link directly, like an old bookmark. The browser must get 403, not a CSV.
        driver.get(Config.baseUrl() + "/api/runs/export");
        assertThat(driver.getPageSource()).contains("PRO_REQUIRED");
    }

    @Test(description = "R11 R12: buying 500 credits shows ₹499.00 + ₹89.82 GST = ₹588.82")
    public void creditPackReceiptShowsPaise() {
        Browser.logIn(driver, Accounts.newProUser());

        BillingPage billing = new BillingPage(driver).open()
                .enterCard(TestData.SUCCESS_CARD)
                .buyPack("PACK_500");

        assertThat(billing.receiptGst()).isEqualTo("₹89.82");
        assertThat(billing.receiptTotal()).isEqualTo("₹588.82");
        assertThat(billing.credits()).isEqualTo("700");
    }
}
