import { Prisma } from "@prisma/client";
import { db } from "@/lib/db";
import { errorResponse } from "@/lib/errors";
import { hashPassword } from "@/lib/password";
import { toPublicUser } from "@/lib/users";
import { isValidEmail, MIN_PASSWORD_LENGTH, readCredentials } from "@/lib/validation";

// POST /api/auth/signup   body: { email, password }
// R18: 201 { user } | 400 invalid input | 409 duplicate email
export async function POST(request: Request) {
  const credentials = await readCredentials(request);
  if (!credentials) {
    return errorResponse(400, "VALIDATION_ERROR", "Send a JSON body with email and password.");
  }
  const { email, password } = credentials;

  if (!isValidEmail(email)) {
    return errorResponse(400, "VALIDATION_ERROR", "Enter a valid email address.");
  }
  if (password.length < MIN_PASSWORD_LENGTH) {
    return errorResponse(
      400,
      "VALIDATION_ERROR",
      `Password must be at least ${MIN_PASSWORD_LENGTH} characters.`,
    );
  }

  try {
    const user = await db.user.create({
      data: { email, passwordHash: await hashPassword(password) },
    });
    return Response.json({ user: toPublicUser(user) }, { status: 201 });
  } catch (error) {
    // P2002 = Prisma's "unique constraint failed" (users.email is unique).
    // Relying on the database, not a "find first" check, means two sign ups
    // racing with the same email still give exactly one 201 and one 409.
    if (error instanceof Prisma.PrismaClientKnownRequestError && error.code === "P2002") {
      return errorResponse(409, "EMAIL_TAKEN", "An account with this email already exists.");
    }
    throw error;
  }
}
