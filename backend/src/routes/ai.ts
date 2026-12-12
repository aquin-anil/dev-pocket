import type { FastifyInstance } from 'fastify';
import { z } from 'zod';
import { prisma } from '../database/prisma.js';

const chatRequestSchema = z.object({
  sessionId: z.string().optional(),
  prompt: z.string().min(1).max(16000),
  model: z.string().default('gemini-2.5-flash')
});

export async function aiRoutes(fastify: FastifyInstance, opts: { geminiApiKey?: string; openRouterKey?: string }) {
  fastify.addHook('preHandler', fastify.authenticate);

  fastify.get('/ai/sessions', async (request) => {
    const sessions = await prisma.aiChatSession.findMany({
      where: { userId: request.user.userId },
      orderBy: { updatedAt: 'desc' },
      include: { messages: { orderBy: { createdAt: 'asc' } } }
    });
    return { sessions };
  });

  fastify.post('/ai/chat', async (request, reply) => {
    const parsed = chatRequestSchema.safeParse(request.body);
    if (!parsed.success) return reply.code(400).send({ error: parsed.error.flatten() });

    const { prompt, model, sessionId } = parsed.data;
    const apiKey = opts.geminiApiKey;
    if (!apiKey) {
      return reply.code(503).send({
        error: 'GEMINI_API_KEY is not configured on backend server.'
      });
    }

    const session = sessionId
      ? await prisma.aiChatSession.findFirst({ where: { id: sessionId, userId: request.user.userId } })
      : await prisma.aiChatSession.create({
          data: { userId: request.user.userId, title: prompt.slice(0, 60), modelName: model }
        });

    if (!session) return reply.code(404).send({ error: 'Chat session not found' });

    const upstream = await fetch(
      `https://generativelanguage.googleapis.com/v1beta/models/${encodeURIComponent(model)}:generateContent?key=${encodeURIComponent(apiKey)}`,
      {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          contents: [{ role: 'user', parts: [{ text: prompt }] }]
        })
      }
    );

    if (!upstream.ok) {
      const errBody = await upstream.text();
      return reply.code(502).send({ error: `Upstream Gemini API error (${upstream.status})`, details: errBody });
    }

    const data = (await upstream.json()) as {
      candidates?: Array<{ content?: { parts?: Array<{ text?: string }> } }>;
    };
    const replyText = data.candidates?.[0]?.content?.parts?.[0]?.text ?? '';

    await prisma.aiChatMessage.createMany({
      data: [
        { sessionId: session.id, role: 'user', content: prompt },
        { sessionId: session.id, role: 'model', content: replyText }
      ]
    });

    return { sessionId: session.id, model, reply: replyText };
  });

  fastify.delete('/ai/sessions/:id', async (request, reply) => {
    const { id } = request.params as { id: string };
    const existing = await prisma.aiChatSession.findFirst({ where: { id, userId: request.user.userId } });
    if (!existing) return reply.code(404).send({ error: 'Session not found' });

    await prisma.aiChatSession.delete({ where: { id } });
    return { deleted: true };
  });
}
