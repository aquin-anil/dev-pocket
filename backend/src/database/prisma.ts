import { PrismaClient } from '@prisma/client';

declare global {
  var __devpocketPrisma: PrismaClient | undefined;
}

export const prisma = globalThis.__devpocketPrisma ?? new PrismaClient();

if (process.env.NODE_ENV !== 'production') {
  globalThis.__devpocketPrisma = prisma;
}
