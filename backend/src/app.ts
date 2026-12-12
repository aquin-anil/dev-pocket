import Fastify from 'fastify';
import cors from '@fastify/cors';
import helmet from '@fastify/helmet';
import rateLimit from '@fastify/rate-limit';
import { loadEnv } from './config/env.js';
import { authPlugin } from './plugins/auth.js';
import { authRoutes } from './routes/auth.js';
import { projectRoutes } from './routes/projects.js';
import { snippetRoutes } from './routes/snippets.js';
import { aiRoutes } from './routes/ai.js';
import { learningRoutes } from './routes/learning.js';

export async function buildApp(overrides?: Partial<ReturnType<typeof loadEnv>>) {
  const env = { ...loadEnv(), ...overrides };
  const app = Fastify({ logger: env.NODE_ENV !== 'test' });

  await app.register(helmet);
  await app.register(cors, {
    origin: env.CORS_ORIGINS.split(',').map((s) => s.trim()),
    credentials: true
  });
  await app.register(rateLimit, {
    max: 120,
    timeWindow: '1 minute'
  });

  await app.register(authPlugin, {
    secret: env.JWT_SECRET,
    expiresIn: env.JWT_EXPIRES_IN
  });

  app.get('/health', async () => ({
    status: 'ok',
    service: 'devpocket-backend',
    timestamp: new Date().toISOString()
  }));

  await app.register(async (api) => {
    await api.register(authRoutes);
    await api.register(projectRoutes);
    await api.register(snippetRoutes);
    await api.register(learningRoutes);
    await api.register(aiRoutes, {
      geminiApiKey: env.GEMINI_API_KEY,
      openRouterKey: env.OPENROUTER_API_KEY
    });
  }, { prefix: '/api/v1' });

  return app;
}
