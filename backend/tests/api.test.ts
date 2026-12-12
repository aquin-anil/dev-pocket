import test from 'node:test';
import assert from 'node:assert/strict';
import { buildApp } from '../src/app.js';

test('GET /health returns ok service metadata', async () => {
  const app = await buildApp({ NODE_ENV: 'test' });
  const res = await app.inject({ method: 'GET', url: '/health' });
  assert.equal(res.statusCode, 200);
  const body = res.json();
  assert.equal(body.status, 'ok');
  assert.equal(body.service, 'devpocket-backend');
  await app.close();
});

test('Protected endpoints reject unauthenticated requests with 401', async () => {
  const app = await buildApp({ NODE_ENV: 'test' });
  const endpoints = ['/api/v1/projects', '/api/v1/snippets', '/api/v1/users/me', '/api/v1/ai/sessions'];
  for (const url of endpoints) {
    const res = await app.inject({ method: 'GET', url });
    assert.equal(res.statusCode, 401, `Expected 401 for ${url}`);
  }
  await app.close();
});

test('POST /api/v1/auth/register validates bad payloads cleanly', async () => {
  const app = await buildApp({ NODE_ENV: 'test' });
  const res = await app.inject({
    method: 'POST',
    url: '/api/v1/auth/register',
    payload: { email: 'not-an-email', username: 'a', displayName: '', password: '123' }
  });
  assert.equal(res.statusCode, 400);
  await app.close();
});
