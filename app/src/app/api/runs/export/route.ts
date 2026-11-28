import type { User } from "@prisma/client";
import type { NextRequest } from "next/server";
import { getSessionUser } from "@/lib/auth";
import { isBugOn } from "@/lib/bugs";
import { db } from "@/lib/db";
import { errorResponse } from "@/lib/errors";

// GET /api/runs/export
// R17: Pro only. Free users get 403 PRO_REQUIRED.
// 200 CSV with columns: created_at, status, charged_as, credits_used, notes (newest first)

// Who may export? The correct rule checks the CURRENT plan (R14: a downgrade
// takes effect immediately). Seeded bug DOWNGRADE_KEEPS_PRO instead checks
// "has this user ever paid for Pro?", so a downgraded user can still export.
async function canExport(user: User, request: NextRequest): Promise<boolean> {
  if (isBugOn(request, "DOWNGRADE_KEEPS_PRO")) {
    const paidForPro = await db.payment.count({
      where: { userId: user.id, type: "SUBSCRIPTION", status: "SUCCEEDED" },
    });
    return user.plan === "PRO" || paidForPro > 0;
  }
  return user.plan === "PRO";
}

// One CSV cell: wrap in quotes, and double any quote inside ("a "b"" -> "a ""b""").
// This keeps commas and new lines inside notes from breaking the columns.
function csvCell(value: string | number): string {
  return `"${String(value).replace(/"/g, '""')}"`;
}

export async function GET(request: NextRequest) {
  const user = await getSessionUser(request);
  if (!user) {
    return errorResponse(401, "UNAUTHORIZED", "Log in to continue.");
  }
  if (!(await canExport(user, request))) {
    return errorResponse(403, "PRO_REQUIRED", "Exporting history is available on the Pro plan.");
  }

  const runs = await db.run.findMany({
    where: { userId: user.id },
    orderBy: [{ createdAt: "desc" }, { id: "desc" }],
  });

  const header = "created_at,status,charged_as,credits_used,notes";
  const rows = runs.map((run) =>
    [run.createdAt.toISOString(), run.status, run.chargedAs, run.creditsUsed, run.notes]
      .map(csvCell)
      .join(","),
  );
  const csv = [header, ...rows].join("\n") + "\n";

  return new Response(csv, {
    headers: {
      "Content-Type": "text/csv; charset=utf-8",
      "Content-Disposition": 'attachment; filename="notemind-history.csv"',
    },
  });
}
