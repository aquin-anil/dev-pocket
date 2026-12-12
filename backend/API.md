# DevPocket REST API Documentation

Base URL: `http://localhost:4000/api/v1`

Authentication: Bearer JWT (`Authorization: Bearer <token>`)

---

## Health
- `GET /health` — Returns `{ "status": "ok", "service": "devpocket-backend", "timestamp": "..." }`

## Authentication & User
- `POST /api/v1/auth/register`
  - Body: `{ email, username, displayName, password }`
  - Returns `201`: `{ token, user }`
- `POST /api/v1/auth/login`
  - Body: `{ email, password }`
  - Returns `200`: `{ token, user }`
- `GET /api/v1/users/me` *(Auth required)*
  - Returns current user profile and `UserSettings`

## Projects *(Auth required)*
- `GET /api/v1/projects` — List user's projects and attached files
- `POST /api/v1/projects` — Create project `{ name, description, language, category, notes, status, githubRepo, favorite }`
- `PATCH /api/v1/projects/:id` — Update project
- `DELETE /api/v1/projects/:id` — Delete project

## Code Snippets *(Auth required)*
- `GET /api/v1/snippets` — List user's saved code snippets
- `POST /api/v1/snippets` — Create snippet `{ title, description, code, language, folder, tags, favorite }`
- `PATCH /api/v1/snippets/:id` — Update snippet
- `DELETE /api/v1/snippets/:id` — Delete snippet

## Learning Center
- `GET /api/v1/learning/courses` — List courses
- `GET /api/v1/learning/progress` *(Auth required)* — User's course progress
- `PUT /api/v1/learning/progress/:courseId` *(Auth required)* — Upsert `{ completedLessons, bookmarkedLessons, lastLessonId, quizScore }`

## DevAI Assistant *(Auth required)*
- `GET /api/v1/ai/sessions` — List chat sessions and messages
- `POST /api/v1/ai/chat` — Send `{ sessionId?, prompt, model }` (server-side Gemini API proxy; never stores secrets on client)
- `DELETE /api/v1/ai/sessions/:id` — Delete session
