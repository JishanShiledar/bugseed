import type { NextRequest } from "next/server";
import { getSessionUser } from "@/lib/auth";
import { rejectBadCard, toPublicPayment } from "@/lib/billing";
import { isBugOn } from "@/lib/bugs";
import { lastFour } from "@/lib/cards";
import { db } from "@/lib/db";
import { errorResponse } from "@/lib/errors";
import { CREDIT_PACKS, isPackId, priceWithGst } from "@/lib/money";
import { toPublicUser } from "@/lib/users";

// POST /api/billing/credit-packs   body: { packId: "PACK_100" | "PACK_500", cardNumber }
// R11: Pro only. 100 credits = Rs 199 + GST = Rs 234.82, 500 credits = Rs 499 + GST = Rs 588.82.
// 200 { payment, user } | 400 bad pack or card | 401 | 402 declined | 403 not Pro
export async function POST(request: NextRequest) {
  const user = await getSessionUser(request);
  if (!user) {
    return errorResponse(401, "UNAUTHORIZED", "Log in to continue.");
  }
  if (user.plan !== "PRO") {
    return errorResponse(403, "PRO_REQUIRED", "Credit packs are available on the Pro plan.");
  }

  const body = await request.json().catch(() => null);
  const packId: unknown = body?.packId;
  // isPackId is a "type guard": after this check TypeScript knows packId is "PACK_100" | "PACK_500".
  if (!isPackId(packId)) {
    return errorResponse(400, "VALIDATION_ERROR", 'packId must be "PACK_100" or "PACK_500".');
  }
  const pack = CREDIT_PACKS[packId];
  const price = priceWithGst(pack.pricePaise, isBugOn(request, "GST_ROUNDING"));

  const cardProblem = await rejectBadCard(body.cardNumber, user.id, "CREDIT_PACK", price);
  if (cardProblem) {
    return cardProblem;
  }

  const [payment, updatedUser] = await db.$transaction([
    db.payment.create({
      data: {
        userId: user.id,
        type: "CREDIT_PACK",
        ...price,
        status: "SUCCEEDED",
        cardLast4: lastFour(body.cardNumber),
      },
    }),
    db.user.update({
      where: { id: user.id },
      data: { credits: { increment: pack.credits } },
    }),
  ]);

  return Response.json({ payment: toPublicPayment(payment), user: toPublicUser(updatedUser) });
}
