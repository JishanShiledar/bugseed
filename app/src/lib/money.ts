// Money rules (R3, R11, R12).
// All money is whole paise (1 rupee = 100 paise), stored as integers, never decimals.
// Why: 0.1 + 0.2 = 0.30000000000000004 with decimals. Integers are always exact.

export const GST_PERCENT = 18;
export const PRO_PLAN_PRICE_PAISE = 29900; // Rs 299 (R3)
export const PRO_PLAN_CREDITS = 200; // R3

export const CREDIT_PACKS = {
  PACK_100: { credits: 100, pricePaise: 19900 }, // Rs 199 (R11)
  PACK_500: { credits: 500, pricePaise: 49900 }, // Rs 499 (R11)
};
// keyof typeof = the names of the object's keys as a type: "PACK_100" | "PACK_500".
export type PackId = keyof typeof CREDIT_PACKS;

export function isPackId(value: unknown): value is PackId {
  return value === "PACK_100" || value === "PACK_500";
}

// R12: GST is 18%, rounded half-up to the nearest paisa.
// Integer maths: amount * 18 / 100, and "+ 50 then floor" rounds half-up.
//   29900 -> 5382 (Rs 53.82)   19900 -> 3582 (Rs 35.82)   49900 -> 8982 (Rs 89.82)
// roundDownToRupees is ONLY for seeded bug GST_ROUNDING: it drops the paise (8982 -> 8900).
export function gstPaise(amountPaise: number, roundDownToRupees = false): number {
  const gst = Math.floor((amountPaise * GST_PERCENT + 50) / 100);
  return roundDownToRupees ? Math.floor(gst / 100) * 100 : gst;
}

export function priceWithGst(amountPaise: number, roundDownToRupees = false) {
  const gst = gstPaise(amountPaise, roundDownToRupees);
  return { amountPaise, gstPaise: gst, totalPaise: amountPaise + gst };
}

// 35282 -> "Rs 352.82" style text for the pages: "₹352.82".
export function formatRupees(paise: number): string {
  return `₹${(paise / 100).toFixed(2)}`;
}
