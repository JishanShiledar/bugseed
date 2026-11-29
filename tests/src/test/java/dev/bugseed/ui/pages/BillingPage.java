package dev.bugseed.ui.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

/** /billing: plan, card field, upgrade to Pro, credit packs, downgrade, receipt. */
public class BillingPage extends BasePage {

    private static final By PLAN = testId("billing-plan");
    private static final By CREDITS = testId("billing-credits");
    private static final By CARD = testId("card-number-input");
    private static final By SUBSCRIBE = testId("subscribe-button");
    private static final By DOWNGRADE = testId("downgrade-button");
    private static final By SUCCESS = testId("billing-success");
    private static final By ERROR = testId("billing-error");
    private static final By RECEIPT_AMOUNT = testId("receipt-amount");
    private static final By RECEIPT_GST = testId("receipt-gst");
    private static final By RECEIPT_TOTAL = testId("receipt-total");

    public BillingPage(WebDriver driver) {
        super(driver);
    }

    public BillingPage open() {
        openPath("/billing");
        visible(PLAN);
        return this;
    }

    public BillingPage enterCard(String cardNumber) {
        type(CARD, cardNumber);
        return this;
    }

    /** Clicks "Pay and upgrade" and waits for the success box. */
    public BillingPage upgrade() {
        click(SUBSCRIBE);
        visible(SUCCESS);
        return this;
    }

    /** Clicks "Pay and upgrade" and returns the error shown. */
    public String upgradeExpectingError() {
        click(SUBSCRIBE);
        return textOf(ERROR);
    }

    public BillingPage buyPack(String packId) {
        click(testId("buy-" + packId.toLowerCase().replace("_", "-")));
        visible(SUCCESS);
        return this;
    }

    public BillingPage downgrade() {
        click(DOWNGRADE);
        visible(SUCCESS);
        return this;
    }

    public String plan() {
        return textOf(PLAN);
    }

    public String credits() {
        return textOf(CREDITS);
    }

    public String receiptAmount() {
        return textOf(RECEIPT_AMOUNT);
    }

    public String receiptGst() {
        return textOf(RECEIPT_GST);
    }

    public String receiptTotal() {
        return textOf(RECEIPT_TOTAL);
    }

    public boolean canUpgrade() {
        return isPresent(SUBSCRIBE);
    }
}
