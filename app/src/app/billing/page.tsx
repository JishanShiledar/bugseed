"use client";

import { useRouter } from "next/navigation";
import { useEffect, useState } from "react";
import AppNav from "@/components/AppNav";
import {
  CREDIT_PACKS,
  formatRupees,
  PRO_PLAN_CREDITS,
  PRO_PLAN_PRICE_PAISE,
  priceWithGst,
  type PackId,
} from "@/lib/money";

// /billing (spec section 3): current plan, upgrade to Pro, buy credit packs (Pro), downgrade.

type Me = { plan: "FREE" | "PRO"; credits: number };
type Payment = { amountPaise: number; gstPaise: number; totalPaise: number; cardLast4: string };

export default function BillingPage() {
  const router = useRouter();
  const [me, setMe] = useState<Me | null>(null);
  const [cardNumber, setCardNumber] = useState("");
  const [busy, setBusy] = useState(false);
  const [message, setMessage] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [receipt, setReceipt] = useState<Payment | null>(null);

  useEffect(() => {
    fetch("/api/me").then(async (response) => {
      if (response.status === 401) {
        router.replace("/login");
        return;
      }
      setMe(await response.json());
    });
  }, [router]);

  // One function for all three actions: call the API, then show the result.
  async function callBilling(url: string, body: object | null, successText: string) {
    setBusy(true);
    setError(null);
    setMessage(null);
    setReceipt(null);
    try {
      const response = await fetch(url, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: body ? JSON.stringify(body) : undefined,
      });
      const data = await response.json();
      if (!response.ok) {
        setError(data?.error?.message ?? "Something went wrong.");
        return;
      }
      setMe(data.user);
      setReceipt(data.payment ?? null);
      setMessage(successText);
    } catch {
      setError("Could not reach the server. Please try again.");
    } finally {
      setBusy(false);
    }
  }

  const pro = priceWithGst(PRO_PLAN_PRICE_PAISE);

  return (
    <>
      <AppNav />
      <main className="mx-auto w-full max-w-2xl flex-1 space-y-6 p-6">
        <h1 className="text-2xl font-semibold text-zinc-900">Billing</h1>

        {me && (
          <p className="text-zinc-700">
            Current plan: <strong data-testid="billing-plan">{me.plan}</strong>
            {" | "}
            Credits: <strong data-testid="billing-credits">{me.credits}</strong>
          </p>
        )}

        {/* One card field for all payments. Test cards only (R13). */}
        {me && (
          <div className="space-y-1">
            <label htmlFor="card-number" className="block text-sm font-medium text-zinc-700">
              Card number
            </label>
            <input
              id="card-number"
              name="cardNumber"
              inputMode="numeric"
              autoComplete="off"
              value={cardNumber}
              onChange={(e) => setCardNumber(e.target.value)}
              aria-describedby="card-hint"
              data-testid="card-number-input"
              className="w-full max-w-xs rounded border border-zinc-300 px-3 py-2 text-zinc-900"
            />
            <p id="card-hint" className="text-xs text-zinc-500">
              Test cards only: 4242 4242 4242 4242 (succeeds), 4000 0000 0000 0002 (declined).
            </p>
          </div>
        )}

        {error && (
          <p role="alert" data-testid="billing-error" className="text-sm text-red-700">
            {error}
          </p>
        )}
        {message && (
          <div role="status" data-testid="billing-success" className="rounded border border-green-300 bg-green-50 p-3 text-sm text-green-900">
            <p>{message}</p>
            {receipt && (
              <p data-testid="receipt">
                Price <span data-testid="receipt-amount">{formatRupees(receipt.amountPaise)}</span>
                {" + GST "}
                <span data-testid="receipt-gst">{formatRupees(receipt.gstPaise)}</span>
                {" = "}
                <span data-testid="receipt-total">{formatRupees(receipt.totalPaise)}</span>
                {` (card ending ${receipt.cardLast4})`}
              </p>
            )}
          </div>
        )}

        {me?.plan === "FREE" && (
          <section className="space-y-2 rounded-lg border border-zinc-200 bg-white p-4" data-testid="upgrade-section">
            <h2 className="text-lg font-semibold text-zinc-900">Upgrade to Pro</h2>
            <p className="text-zinc-700">
              {PRO_PLAN_CREDITS} credits, no daily limit. {formatRupees(pro.amountPaise)} + 18% GST{" "}
              {formatRupees(pro.gstPaise)} = <strong>{formatRupees(pro.totalPaise)}</strong>
            </p>
            <button
              type="button"
              disabled={busy}
              onClick={() => callBilling("/api/billing/subscribe", { cardNumber }, "You are now on the Pro plan.")}
              data-testid="subscribe-button"
              className="rounded bg-zinc-900 px-4 py-2 font-medium text-white disabled:opacity-50"
            >
              Pay {formatRupees(pro.totalPaise)} and upgrade
            </button>
          </section>
        )}

        {me?.plan === "PRO" && (
          <section className="space-y-3 rounded-lg border border-zinc-200 bg-white p-4" data-testid="credit-packs-section">
            <h2 className="text-lg font-semibold text-zinc-900">Buy credits</h2>
            {/* Object.entries turns { PACK_100: {...}, PACK_500: {...} } into [key, value] pairs. */}
            {(Object.entries(CREDIT_PACKS) as [PackId, (typeof CREDIT_PACKS)[PackId]][]).map(([packId, pack]) => {
              const price = priceWithGst(pack.pricePaise);
              return (
                <div key={packId} className="flex items-center justify-between gap-4">
                  <p className="text-zinc-700">
                    {pack.credits} credits: {formatRupees(price.amountPaise)} + GST {formatRupees(price.gstPaise)} ={" "}
                    <strong>{formatRupees(price.totalPaise)}</strong>
                  </p>
                  <button
                    type="button"
                    disabled={busy}
                    onClick={() => callBilling("/api/billing/credit-packs", { packId, cardNumber }, `${pack.credits} credits added.`)}
                    data-testid={`buy-${packId.toLowerCase().replace("_", "-")}`}
                    className="shrink-0 rounded bg-zinc-900 px-4 py-2 text-sm font-medium text-white disabled:opacity-50"
                  >
                    Buy {pack.credits}
                  </button>
                </div>
              );
            })}
          </section>
        )}

        {me?.plan === "PRO" && (
          <section className="space-y-2 rounded-lg border border-zinc-200 bg-white p-4">
            <h2 className="text-lg font-semibold text-zinc-900">Downgrade to Free</h2>
            <p className="text-sm text-zinc-600">
              Takes effect immediately. Your unused credits stay on your account for when you upgrade again.
            </p>
            <button
              type="button"
              disabled={busy}
              onClick={() => callBilling("/api/billing/downgrade", null, "You are now on the Free plan.")}
              data-testid="downgrade-button"
              className="rounded border border-zinc-300 px-4 py-2 font-medium text-zinc-900 disabled:opacity-50"
            >
              Downgrade
            </button>
          </section>
        )}
      </main>
    </>
  );
}
