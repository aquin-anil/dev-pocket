import type { FastifyInstance } from 'fastify';
import bcrypt from 'bcryptjs';
import { z } from 'zod';
import { prisma } from '../database/prisma.js';

const registerSchema = z.object({
  email: z.string().email(),
  username: z.string().min(2).max(40).regex(/^[a-zA-Z0-9_.-]+$/),
  displayName: z.string().min(1).max(80),
  password: z.string().min(8).max(128)
});

const loginSchema = z.object({
  email: z.string().email(),
  password: z.string().min(1)
});

export async function authRoutes(fastify: FastifyInstance) {
  fastify.post('/auth/register', async (request, reply) => {
    const body = registerSchema.safeParse(request.body);
    if (!body.success) {
      return reply.code(400).send({ error: 'Invalid input', details: body.error.flatten() });
    }

    const { email, username, displayName, password } = body.data;
    const existing = await prisma.user.findFirst({
      where: { OR: [{ email }, { username }] }
    });
    if (existing) {
      return reply.code(409).send({ error: 'Email or username already exists' });
    }

    const passwordHash = await bcrypt.hash(password, 12);
    const user = await prisma.user.create({
      data: {
        email,
        username,
        displayName,
        passwordHash,
        settings: { create: {} }
      },
      select: { id: true, email: true, username: true, displayName: true, subscriptionTier: true }
    });

    const token = fastify.jwt.sign({ userId: user.id, email: user.email });
    return reply.code(201).send({ token, user });
  });

  fastify.post('/auth/login', async (request, reply) => {
    const body = loginSchema.safeParse(request.body);
    if (!body.success) {
      return reply.code(400).send({ error: 'Invalid credentials payload' });
    }

    const user = await prisma.user.findUnique({ where: { email: body.data.email } });
    if (!user || !user.passwordHash) {
      return reply.code(401).send({ error: 'Invalid email or password' });
    }

    const valid = await bcrypt.compare(body.data.password, user.passwordHash);
    if (!valid) {
      return reply.code(401).send({ error: 'Invalid email or password' });
    }

    const token = fastify.jwt.sign({ userId: user.id, email: user.email });
    return {
      token,
      user: {
        id: user.id,
        email: user.email,
        username: user.username,
        displayName: user.displayName,
        subscriptionTier: user.subscriptionTier
      }
    };
  });

  fastify.get('/users/me', { preHandler: [fastify.authenticate] }, async (request, reply) => {
    const user = await prisma.user.findUnique({
      where: { id: request.user.userId },
      select: {
        id: true,
        email: true,
        username: true,
        displayName: true,
        developerLevel: true,
        favoriteLanguages: true,
        subscriptionTier: true,
        settings: true
      }
    });
    if (!user) return reply.code(404).send({ error: 'User not found' });
    return { user };
  });
}
