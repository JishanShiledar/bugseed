// Fake payments (decision D2, rule R13). No real card is ever charged.
//   4242424242424242 -> payment succeeds
//   4000000000000002 -> card declined (402), nothing charged or granted
//   anything else    -> invalid card (400)

export const SUCCESS_CARD = "4242424242424242";
export const DECLINED_CARD = "4000000000000002";

export type CardResult = "SUCCEEDED" | "DECLINED" | "INVALID";

export function checkCard(cardNumber: string): CardResult {
  const digits = cardNumber.replace(/\s/g, ""); // allow "4242 4242 4242 4242"
  if (digits === SUCCESS_CARD) return "SUCCEEDED";
  if (digits === DECLINED_CARD) return "DECLINED";
  return "INVALID";
}

export function lastFour(cardNumber: string): string {
  return cardNumber.replace(/\s/g, "").slice(-4);
}
