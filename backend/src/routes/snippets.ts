import type { FastifyInstance } from 'fastify';
import { z } from 'zod';
import { prisma } from '../database/prisma.js';

const snippetSchema = z.object({
  title: z.string().min(1).max(100),
  description: z.string().max(500).default(''),
  code: z.string().min(1).max(50000),
  language: z.string().min(1).max(30),
  folder: z.string().max(50).default('General'),
  tags: z.array(z.string().max(24)).max(10).default([]),
  favorite: z.boolean().default(false)
});

export async function snippetRoutes(fastify: FastifyInstance) {
  fastify.addHook('preHandler', fastify.authenticate);

  fastify.get('/snippets', async (request) => {
    const snippets = await prisma.codeSnippet.findMany({
      where: { userId: request.user.userId },
      orderBy: { updatedAt: 'desc' }
    });
    return { snippets };
  });

  fastify.post('/snippets', async (request, reply) => {
    const parsed = snippetSchema.safeParse(request.body);
    if (!parsed.success) return reply.code(400).send({ error: parsed.error.flatten() });

    const snippet = await prisma.codeSnippet.create({
      data: { ...parsed.data, userId: request.user.userId }
    });
    return reply.code(201).send({ snippet });
  });

  fastify.patch('/snippets/:id', async (request, reply) => {
    const { id } = request.params as { id: string };
    const parsed = snippetSchema.partial().safeParse(request.body);
    if (!parsed.success) return reply.code(400).send({ error: parsed.error.flatten() });

    const existing = await prisma.codeSnippet.findFirst({ where: { id, userId: request.user.userId } });
    if (!existing) return reply.code(404).send({ error: 'Snippet not found' });

    const snippet = await prisma.codeSnippet.update({ where: { id }, data: parsed.data });
    return { snippet };
  });

  fastify.delete('/snippets/:id', async (request, reply) => {
    const { id } = request.params as { id: string };
    const existing = await prisma.codeSnippet.findFirst({ where: { id, userId: request.user.userId } });
    if (!existing) return reply.code(404).send({ error: 'Snippet not found' });

    await prisma.codeSnippet.delete({ where: { id } });
    return { deleted: true };
  });
}
