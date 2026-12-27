# DevPocket — Everything a developer needs, in one pocket.

DevPocket is an Android developer toolkit (Kotlin + Jetpack Compose + Material 3) paired with an optional Node.js / Fastify / PostgreSQL + Prisma backend API and Firebase Cloud Sync + Firebase AI Logic integration.

## Direct Links & APK

- **Live Preview (Streaming Emulator):** [Open DevPocket Preview](https://ais-dev-egf7vyhplmxbng3d6ox6ub-524577821568.asia-southeast1.run.app)
- **Shared App Link:** [Open Shared DevPocket App](https://ais-pre-egf7vyhplmxbng3d6ox6ub-524577821568.asia-southeast1.run.app)
- **Download Debug APK (`v1.0`, Build `1`):** Build outputs (`app/build/`) are excluded by `.gitignore`, so the APK is not stored on the `main` branch. Download it instead from:
  - **GitHub Actions:** Open the **Actions** tab → **Build DevPocket APK** → download the `DevPocket-debug-apk` artifact (defined in [`.github/workflows/build-apk.yml`](.github/workflows/build-apk.yml)).
  - **GitHub Releases:** Push a version tag (e.g., `git tag v1.0 && git push origin v1.0`) to automatically attach `app-debug.apk` to the **Releases** page.
  - **AI Studio:** Export a signed APK or AAB directly from the AI Studio settings menu.
- **REST API Reference:** [`backend/API.md`](backend/API.md)

---

## Features

1. **Home Dashboard**: Welcome banner, quick tools, daily coding challenge, recently opened files, saved snippets & projects shortcuts, GitHub overview, learning progress, DevAI shortcut, developer resources, and widget visibility customization.
2. **46 Working Developer Tools**:
   - **22 Code Tools**: JSON Formatter/Validator/Minifier, HTML/CSS/JS/XML/SQL Formatters, Markdown Preview, Regex Tester, Base64 Encoder/Decoder, URL Encoder/Decoder, UUID Generator, Hash Generator (MD5/SHA-1/SHA-256/SHA-512), Text Diff Checker, Case Converter, Word Counter, Timestamp Converter, Color Converter (HEX/RGB/HSL/HSV/CMYK), and pure-Kotlin QR Code Generator.
   - **8 API Tools**: API Tester, HTTP Request Builder, JSON Response Viewer, Header Viewer, Request History, API Collections, Environment Variables (`{{var}}`), and API Response Formatter.
   - **10 Utility Tools**: Git Command Helper, Linux Command Helper + `chmod` calculator, Cron Generator, JWT Decoder, SemVer Comparator, Lorem Ipsum Generator, Random Data Generator, HTML Entity Converter, Text Converter, and Character Counter.
   - **6 Network Tools**: DNS Lookup (DNS-over-HTTPS), IP Information, Domain Information (RDAP), URL Inspector, HTTP Header Security Checker, and SSL/TLS Certificate Inspector.
3. **Code Editor**: Syntax highlighting across 16 languages, line numbers, multi-file tabs, file explorer, auto-indent, find & replace, snippet templates, 4 editor color themes, font size controls, auto-save, and safe execution sandboxes (local WebView for HTML/CSS/JS, local SQLite for SQL, local JSON validator, and configurable Piston-compatible remote execution).
4. **GitHub Integration**: Personal Access Token & OAuth Device Flow sign-in, public user lookup, repository search, source tree & file viewer ("Open in Editor"), README markdown preview, branches, commits, issues/PRs, language breakdown, and favorite repos.
5. **DevAI Assistant**: Streaming responses via Firebase AI Logic (`gemini-4-hydrogen`, `gemini-3.5-flash-lite`, `gemini-3.8-flash`) or optional OpenRouter BYOK stored encrypted in Android Keystore, markdown rendering with "Open in Editor" code cards, chat history, regenerate, and quick prompts.
6. **Learning Center (14 Courses)**: HTML, CSS, JavaScript, Python, Java, Kotlin, C, C++, SQL, Git & GitHub, React, Node.js, Rust, and Go with lessons, code examples, exercises, hints, bookmarks, progress tracking, and MCQ quizzes.
7. **Snippets & Project Managers**: Full Room CRUD + Cloud Firestore sync + JSON export/import via Android Storage Access Framework.

---

## Project Structure

```
.
├── app/                     # Android Kotlin + Jetpack Compose application
├── backend/                 # Node.js + Fastify + TypeScript + PostgreSQL + Prisma API
├── firebase-blueprint.json  # Firestore schema specification
├── firestore.rules          # Zero-trust Firestore security rules
└── firestore.test.js        # Firestore emulator rules test suite
```

---

## Android Build & Run Instructions

### Prerequisites
- Android Studio Ladybug / Meerkat or JDK 17+
- Android SDK 36 (`compileSdk = 36`, `minSdk = 24`)

### Build Debug APK
```bash
./gradlew :app:assembleDebug
```

### Run Unit & Robolectric Tests
```bash
./gradlew :app:testDebugUnitTest
```

### Generate Release AAB for Google Play
Set keystore environment variables (`KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`) and run:
```bash
./gradlew :app:bundleRelease
```

---

## Backend Setup (Node.js + Fastify + PostgreSQL + Prisma)

1. Configure environment variables:
   ```bash
   cd backend
   cp .env.example .env
   # Edit .env with your PostgreSQL DATABASE_URL and strong JWT_SECRET
   ```
2. Install dependencies & initialize PostgreSQL schema:
   ```bash
   npm install
   npx prisma generate
   npx prisma db push
   ```
3. Run development or production server:
   ```bash
   npm run dev        # development with hot reload
   npm run build && npm start  # production build
   ```
4. Run backend tests:
   ```bash
   npm test
   ```

See [`backend/API.md`](backend/API.md) for full endpoint documentation.
