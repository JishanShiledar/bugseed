import { db } from "@/lib/db";
import { errorResponse } from "@/lib/errors";
import { hashPassword } from "@/lib/password";
import { isTestMode } from "@/lib/test-mode";

// POST /api/test/reset   (spec section 7, TEST_MODE only)
// Clears all tables and creates the two seed users, so every test starts from
// the same known data. Returns 404 on the live site.

const SEED_PASSWORD = "Password123";

export async function POST() {
  if (!isTestMode()) {
    return errorResponse(404, "NOT_FOUND", "Not found.");
  }

  const passwordHash = await hashPassword(SEED_PASSWORD);

  // A transaction: all steps succeed together or none do (like @Transactional in Spring).
  // Children (payments, runs) are deleted before users.
  await db.$transaction([
    db.payment.deleteMany(),
    db.run.deleteMany(),
    db.user.deleteMany(),
    db.user.create({ data: { email: "free@test.dev", passwordHash, plan: "FREE", credits: 0 } }),
    db.user.create({ data: { email: "pro@test.dev", passwordHash, plan: "PRO", credits: 200 } }),
  ]);

  return Response.json({
    status: "reset",
    users: [
      { email: "free@test.dev", plan: "FREE", credits: 0 },
      { email: "pro@test.dev", plan: "PRO", credits: 200 },
    ],
  });
}
