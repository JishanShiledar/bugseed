import type { Payment, PaymentType } from "@prisma/client";
import { checkCard, lastFour } from "@/lib/cards";
import { db } from "@/lib/db";
import { errorResponse } from "@/lib/errors";

// What the API shows about a payment (spec section 4).
export function toPublicPayment(payment: Payment) {
  return {
    id: payment.id,
    type: payment.type,
    amountPaise: payment.amountPaise,
    gstPaise: payment.gstPaise,
    totalPaise: payment.totalPaise,
    status: payment.status,
    cardLast4: payment.cardLast4,
  };
}

type Price = { amountPaise: number; gstPaise: number; totalPaise: number };

// R13: checks the test card before anything is granted.
// Returns an error Response for a bad or declined card, or null when the card is OK.
// A declined attempt is saved as a DECLINED payment (useful history), but nothing is granted.
export async function rejectBadCard(
  cardNumber: unknown,
  userId: string,
  type: PaymentType,
  price: Price,
): Promise<Response | null> {
  if (typeof cardNumber !== "string") {
    return errorResponse(400, "VALIDATION_ERROR", "cardNumber is required.");
  }
  const result = checkCard(cardNumber);
  if (result === "INVALID") {
    return errorResponse(400, "INVALID_CARD", "Use a test card: 4242 4242 4242 4242.");
  }
  if (result === "DECLINED") {
    await db.payment.create({
      data: { userId, type, ...price, status: "DECLINED", cardLast4: lastFour(cardNumber) },
    });
    return errorResponse(402, "CARD_DECLINED", "Your card was declined. You were not charged.");
  }
  return null;
}
