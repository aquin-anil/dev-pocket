import type { FastifyInstance } from 'fastify';
import { z } from 'zod';
import { prisma } from '../database/prisma.js';

const progressSchema = z.object({
  completedLessons: z.array(z.string()).default([]),
  bookmarkedLessons: z.array(z.string()).default([]),
  lastLessonId: z.string().default(''),
  quizScore: z.number().int().min(0).max(100).default(0)
});

export async function learningRoutes(fastify: FastifyInstance) {
  fastify.get('/learning/courses', async () => {
    const courses = await prisma.learningCourse.findMany({ orderBy: { id: 'asc' } });
    return { courses };
  });

  fastify.get('/learning/progress', { preHandler: [fastify.authenticate] }, async (request) => {
    const progress = await prisma.learningProgress.findMany({
      where: { userId: request.user.userId }
    });
    return { progress };
  });

  fastify.put('/learning/progress/:courseId', { preHandler: [fastify.authenticate] }, async (request, reply) => {
    const { courseId } = request.params as { courseId: string };
    const parsed = progressSchema.safeParse(request.body);
    if (!parsed.success) return reply.code(400).send({ error: parsed.error.flatten() });

    const upserted = await prisma.learningProgress.upsert({
      where: { userId_courseId: { userId: request.user.userId, courseId } },
      create: { userId: request.user.userId, courseId, ...parsed.data },
      update: parsed.data
    });
    return { progress: upserted };
  });
}
