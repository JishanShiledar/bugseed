import { jwtVerify, SignJWT } from "jose";

// Login sessions are JWTs (spec section 4, decision D2).
// A JWT is a small signed text token: "this is user X, valid until Y".
// Anyone can read it, but only the server (which knows JWT_SECRET) can create
// a valid one, so the server can trust it without a database lookup.

export const SESSION_COOKIE = "session";
export const SESSION_DAYS = 7;
const SESSION_SECONDS = SESSION_DAYS * 24 * 60 * 60;

function secretKey(): Uint8Array {
  const secret = process.env.JWT_SECRET;
  if (!secret) {
    throw new Error("JWT_SECRET is not set");
  }
  return new TextEncoder().encode(secret);
}

// Creates a token for one user. "sub" (subject) is the standard JWT field for "who".
export async function createSessionToken(userId: string): Promise<string> {
  return new SignJWT()
    .setProtectedHeader({ alg: "HS256" })
    .setSubject(userId)
    .setIssuedAt()
    .setExpirationTime(`${SESSION_DAYS}d`)
    .sign(secretKey());
}

// Returns the user id inside a valid token, or null if the token is missing,
// tampered with, or expired.
export async function readSessionToken(token: string): Promise<string | null> {
  try {
    const { payload } = await jwtVerify(token, secretKey(), { algorithms: ["HS256"] });
    return payload.sub ?? null;
  } catch {
    return null;
  }
}

// Cookie settings for the session cookie.
// httpOnly: page JavaScript cannot read it (protects the token from XSS).
// sameSite "lax": the browser does not send it on cross-site form posts.
// secure: HTTPS only, switched on for the live site.
export const sessionCookieOptions = {
  httpOnly: true,
  sameSite: "lax" as const,
  secure: process.env.NODE_ENV === "production",
  path: "/",
  maxAge: SESSION_SECONDS,
};
