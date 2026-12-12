import type { FastifyInstance } from 'fastify';
import { z } from 'zod';
import { prisma } from '../database/prisma.js';

const projectSchema = z.object({
  name: z.string().min(1).max(80),
  description: z.string().max(500).default(''),
  language: z.string().min(1).max(30),
  category: z.string().max(40).default('General'),
  notes: z.string().max(5000).default(''),
  status: z.enum(['ACTIVE', 'COMPLETED', 'ARCHIVED']).default('ACTIVE'),
  githubRepo: z.string().max(150).nullable().optional(),
  favorite: z.boolean().default(false)
});

export async function projectRoutes(fastify: FastifyInstance) {
  fastify.addHook('preHandler', fastify.authenticate);

  fastify.get('/projects', async (request) => {
    const projects = await prisma.project.findMany({
      where: { userId: request.user.userId },
      orderBy: { updatedAt: 'desc' },
      include: { files: { select: { id: true, name: true, language: true, updatedAt: true } } }
    });
    return { projects };
  });

  fastify.post('/projects', async (request, reply) => {
    const parsed = projectSchema.safeParse(request.body);
    if (!parsed.success) return reply.code(400).send({ error: parsed.error.flatten() });

    const project = await prisma.project.create({
      data: { ...parsed.data, userId: request.user.userId }
    });
    return reply.code(201).send({ project });
  });

  fastify.patch('/projects/:id', async (request, reply) => {
    const { id } = request.params as { id: string };
    const parsed = projectSchema.partial().safeParse(request.body);
    if (!parsed.success) return reply.code(400).send({ error: parsed.error.flatten() });

    const existing = await prisma.project.findFirst({ where: { id, userId: request.user.userId } });
    if (!existing) return reply.code(404).send({ error: 'Project not found' });

    const updated = await prisma.project.update({ where: { id }, data: parsed.data });
    return { project: updated };
  });

  fastify.delete('/projects/:id', async (request, reply) => {
    const { id } = request.params as { id: string };
    const existing = await prisma.project.findFirst({ where: { id, userId: request.user.userId } });
    if (!existing) return reply.code(404).send({ error: 'Project not found' });

    await prisma.project.delete({ where: { id } });
    return { deleted: true };
  });
}
