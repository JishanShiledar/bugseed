import { db } from "@/lib/db";

// GET /api/health
// Spec section 4: 200 { status: "ok", db: "ok" }.
// Tests call this first to make sure the app and database are up before running.
export async function GET() {
  try {
    await db.$queryRaw`SELECT 1`;
    return Response.json({ status: "ok", db: "ok" });
  } catch {
    return Response.json({ status: "error", db: "down" }, { status: 503 });
  }
}
