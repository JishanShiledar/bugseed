import type { NextRequest } from "next/server";
import { getSessionUser } from "@/lib/auth";
import { rejectBadCard, toPublicPayment } from "@/lib/billing";
import { isBugOn } from "@/lib/bugs";
import { lastFour } from "@/lib/cards";
import { db } from "@/lib/db";
import { errorResponse } from "@/lib/errors";
import { PRO_PLAN_CREDITS, PRO_PLAN_PRICE_PAISE, priceWithGst } from "@/lib/money";
import { toPublicUser } from "@/lib/users";

// POST /api/billing/subscribe   body: { cardNumber }
// R3: Pro costs Rs 299 + 18% GST = Rs 352.82 and adds 200 credits.
// 200 { payment, user } | 400 bad card | 401 | 402 declined | 409 already Pro
export async function POST(request: NextRequest) {
  const user = await getSessionUser(request);
  if (!user) {
    return errorResponse(401, "UNAUTHORIZED", "Log in to continue.");
  }
  if (user.plan === "PRO") {
    return errorResponse(409, "ALREADY_PRO", "You are already on the Pro plan.");
  }

  const body = await request.json().catch(() => null);
  const price = priceWithGst(PRO_PLAN_PRICE_PAISE, isBugOn(request, "GST_ROUNDING"));
  const cardProblem = await rejectBadCard(body?.cardNumber, user.id, "SUBSCRIPTION", price);
  if (cardProblem) {
    return cardProblem;
  }

  // Save the payment and upgrade the user together: both happen, or neither.
  // R14: credits kept from an earlier Pro period are still there; 200 more are added.
  const [payment, updatedUser] = await db.$transaction([
    db.payment.create({
      data: {
        userId: user.id,
        type: "SUBSCRIPTION",
        ...price,
        status: "SUCCEEDED",
        cardLast4: lastFour(body.cardNumber),
      },
    }),
    db.user.update({
      where: { id: user.id },
      data: { plan: "PRO", credits: { increment: PRO_PLAN_CREDITS } },
    }),
  ]);

  return Response.json({ payment: toPublicPayment(payment), user: toPublicUser(updatedUser) });
}
