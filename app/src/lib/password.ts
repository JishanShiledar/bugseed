import bcrypt from "bcryptjs";

// Passwords are never stored. We store a bcrypt hash: a one-way scramble that
// includes a random salt, so two users with the same password get different hashes.
// 10 rounds is the common default: slow enough to resist guessing, fast enough for tests.
const ROUNDS = 10;

export function hashPassword(plain: string): Promise<string> {
  return bcrypt.hash(plain, ROUNDS);
}

export function verifyPassword(plain: string, hash: string): Promise<boolean> {
  return bcrypt.compare(plain, hash);
}
