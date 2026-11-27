import { PrismaClient } from "@prisma/client";

// One shared database client for the whole app.
// In development, Next.js reloads code on every change; keeping the client on
// globalThis stops each reload from opening a new pool of connections.
const globalForPrisma = globalThis as unknown as { prisma?: PrismaClient };

export const db = globalForPrisma.prisma ?? new PrismaClient();

if (process.env.NODE_ENV !== "production") {
  globalForPrisma.prisma = db;
}
