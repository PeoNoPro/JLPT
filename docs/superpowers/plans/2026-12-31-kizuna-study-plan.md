# KizunaStudy Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build `KizunaStudy`, a standalone, single-user, offline-capable Japanese study web app on `localhost` extracted from `KizunaTutor`, connected to a new isolated Supabase database (`mcerwgfutwidqjdvokbs`).

**Architecture:** A trimmed Spring Boot 3.3.4 (Java 17) backend on port `8080` exposes REST APIs for Vocabulary, Grammar, Kanji Dictionary, and no-auth Flashcard Decks (`owner_key = "local-owner"`). A Node.js static/proxy server (`frontend/server.js`) on port `3000` serves the 7 kept HTML/JS pages with locally bundled Tailwind CSS and SheetJS (`XLSX`) so no learning feature depends on external CDNs or AI/Google APIs.

**Tech Stack:** Java 17, Spring Boot 3.3.4 (Web, Data JPA, JDBC, Validation), PostgreSQL (Supabase), Node.js, Vanilla JS, Tailwind CSS (local build), SheetJS (`xlsx` local bundle).

**Spec:** [2026-12-31-kizuna-study-design.md](file:///C:/Users/Vuh26/.gemini/antigravity/brain/14d650a0-ef13-4b24-b044-d3db501f87b4/2026-12-31-kizuna-study-design.md)

## Global Constraints

- Target directory: `C:\Users\Vuh26\.gemini\antigravity\scratch\KizunaStudy` (never modify `c:\Users\Vuh26\Desktop\Project\KizunaTutor`).
- Database isolation: Connect only to Supabase project `mcerwgfutwidqjdvokbs` via local gitignored `.env` (`DB_URL`, `DB_USERNAME`, `DB_PASSWORD`); never commit `.env` or passwords.
- Only 4 tables in database: `vocabularies`, `grammars`, `kanji_dictionary`, `learner_flashcard_decks`.
- Single-user, no-login: No Spring Security, no JWT, no login/register pages; `FlashcardDeckController` uses `owner_key = "local-owner"`.
- Zero external runtime network calls in learning features: No `cdn.tailwindcss.com`, no external SheetJS/font CDNs, no `hydrateSvgDataIfMissing` CDN fetches.
- Excluded features: `kana-quiz`, `kanji-game`, `handwriting-search`, `shodo-practice`, `ai-writing`, `ai-reading`, `practice`, and adding individual words from lookup pages to decks (deferred).

## Review Focus

1. **Malformed `cards_json` in `learner_flashcard_decks`:** Passing invalid JSON or `null` in `cards_json` must return `[]` rather than throwing HTTP 500 — tested in Task 3.
2. **Excel (`.xlsx`) upload edge cases:** Empty rows, missing columns, or 2-column vs multi-column sheets must be parsed cleanly without saving empty cards — tested in Task 5.
3. **No-login `owner_key` & auto-created table:** `FlashcardDeckController` must work without any `Authorization` header and create `learner_flashcard_decks` if missing — tested in Task 3.
4. **Offline frontend assets:** Kept HTML pages must contain zero references to `cdn.tailwindcss.com`, `cdn.jsdelivr.net`, `unpkg.com`, or `fonts.googleapis.com` — tested in Task 4.
5. **Kanji lookup with null `svg_data`:** `KanjiDictionaryServiceImpl` must return kanji metadata with `svgData = null` and make zero outbound HTTP calls — tested in Task 2.

---

### Task 1: Project Scaffold, Isolation Config & Database Schema + Seed

**Files:**
- Create: `C:\Users\Vuh26\.gemini\antigravity\scratch\KizunaStudy\.gitignore`
- Create: `C:\Users\Vuh26\.gemini\antigravity\scratch\KizunaStudy\.env.example`
- Create: `C:\Users\Vuh26\.gemini\antigravity\scratch\KizunaStudy\.env` (gitignored, user's new Supabase credentials)
- Create: `C:\Users\Vuh26\.gemini\antigravity\scratch\KizunaStudy\database\schema.sql`
- Copy from `KizunaTutor`: `database\seeds\vocabularies_seed.sql`, `grammars_seed.sql`, `kanji_dictionary_seed.sql`
- Copy docs: `docs\superpowers\specs\2026-12-31-kizuna-study-design.md`, `docs\superpowers\plans\2026-12-31-kizuna-study-plan.md`

**Interfaces:**
- Produces: PostgreSQL tables `vocabularies`, `grammars`, `kanji_dictionary`, `learner_flashcard_decks` in Supabase `mcerwgfutwidqjdvokbs` populated with seed data.

- [ ] **Step 1: Initialize `KizunaStudy` directory, `.gitignore`, `.env.example`, and `.env`**
  Ensure `.gitignore` ignores `.env`, `target/`, `node_modules/`, and `.DS_Store`. Configure `.env` with `DB_URL=jdbc:postgresql://aws-0-ap-southeast-1.pooler.supabase.com:6543/postgres?sslmode=require&prepareThreshold=0` (or exact Supabase pooler host for `mcerwgfutwidqjdvokbs`), `DB_USERNAME`, `DB_PASSWORD`, and `SERVER_PORT=8080`.
- [ ] **Step 2: Create `database/schema.sql` for the 4 tables**
  Include `jlpt_level_enum` (`'N5','N4','N3','N2','N1'`) if needed by `kanji_dictionary`, plus `CREATE TABLE IF NOT EXISTS` for `vocabularies`, `grammars`, `kanji_dictionary`, and `learner_flashcard_decks` matching `KizunaTutor`'s column definitions.
- [ ] **Step 3: Copy seed SQL files from `KizunaTutor/database/seeds/`**
  Copy `vocabularies_seed.sql`, `grammars_seed.sql`, and `kanji_dictionary_seed.sql` into `KizunaStudy/database/seeds/`.
- [ ] **Step 4: Apply schema and seeds to Supabase `mcerwgfutwidqjdvokbs` and verify row counts**
  Run `psql` (or a small Node `pg` / Java JDBC runner) against the new Supabase DB to execute `schema.sql` and the 3 seed files.
  Expected: `SELECT count(*) FROM vocabularies` > 0, `grammars` > 0, `kanji_dictionary` > 0, `learner_flashcard_decks` exists.
- [ ] **Step 5: Initialize git repo and commit (without `.env`)**
  Run: `git init && git add .gitignore .env.example database/ docs/ && git commit -m "chore: scaffold KizunaStudy and database schema"`

---

### Task 2: Minimal Spring Boot Backend (`Vocabulary`, `Grammar`, `KanjiDictionary`)

**Files:**
- Create: `backend/pom.xml` (copied & trimmed from `KizunaTutor/backend/pom.xml` — remove `security`, `oauth2-client`, `mail`, `aws-sdk`, `jjwt`, `thymeleaf`)
- Create: `backend/src/main/resources/application.yml`
- Create: `backend/src/main/java/com/kizuna/KizunaStudyApplication.java`
- Create: `backend/src/main/java/com/kizuna/core/exception/{BusinessException,ResourceNotFoundException,GlobalExceptionHandler}.java`
- Create: `backend/src/main/java/com/kizuna/features/learning_support/controller/{VocabularyController,GrammarController,KanjiDictionaryController}.java`
- Create: `backend/src/main/java/com/kizuna/features/learning_support/entity/{JlptLevel,KanjiDictionary}.java`
- Create: `backend/src/main/java/com/kizuna/features/learning_support/dto/KanjiCardDto.java`
- Create: `backend/src/main/java/com/kizuna/features/learning_support/repository/KanjiDictionaryRepository.java`
- Create: `backend/src/main/java/com/kizuna/features/learning_support/service/KanjiDictionaryService.java`
- Create: `backend/src/main/java/com/kizuna/features/learning_support/service/impl/KanjiDictionaryServiceImpl.java`
- Create: `backend/src/main/java/com/kizuna/features/learning_support/util/KanjiReadingNormalizer.java`
- Test: `backend/src/test/java/com/kizuna/features/learning_support/KanjiDictionaryServiceTest.java`
- Test: `backend/src/test/java/com/kizuna/features/learning_support/VocabGrammarControllerTest.java`

**Interfaces:**
- Consumes: `vocabularies`, `grammars`, `kanji_dictionary` tables from Task 1.
- Produces: REST endpoints `/api/learner/topics`, `/api/learner/vocabularies/*`, `/api/learner/grammar/*`, `/api/learner/kanji/*` (and `/api/kanji/*`).

- [ ] **Step 1: Write failing unit/MockMvc tests**
  - `KanjiDictionaryServiceTest.getKanjiDetail_whenSvgMissing_doesNotCallCdnAndReturnsNullSvg()`: mocks `KanjiDictionaryRepository` returning a `KanjiDictionary` with `svgData = null`; asserts `result.getSvgData() == null` and no HTTP client is invoked.
  - `VocabGrammarControllerTest.getTopics_and_getGrammar_return200WithoutAuth()`: MockMvc with mocked `JdbcTemplate` verifying `/api/learner/topics` and `/api/learner/grammar` return `200 OK` without auth headers.
- [ ] **Step 2: Run tests to verify they fail**
  Run: `.\mvnw.cmd test -Dtest=KanjiDictionaryServiceTest,VocabGrammarControllerTest`
  Expected: FAIL (classes not yet created).
- [ ] **Step 3: Create `pom.xml`, `application.yml`, core exceptions, and copy/trim Vocabulary, Grammar, and Kanji classes**
  In `KanjiDictionaryServiceImpl`, remove/disable `hydrateSvgDataIfMissing` CDN fetching and `searchByStrokes` if unused. Remove `@PreAuthorize` or security imports from controllers.
- [ ] **Step 4: Run tests to verify they pass**
  Run: `.\mvnw.cmd test -Dtest=KanjiDictionaryServiceTest,VocabGrammarControllerTest`
  Expected: PASS.
- [ ] **Step 5: Commit**
  Run: `git add backend/ && git commit -m "feat: add trimmed Spring Boot backend for vocab, grammar, and kanji"`

---

### Task 3: No-Auth `FlashcardDeckController` (`owner_key = "local-owner"`)

**Files:**
- Create: `backend/src/main/java/com/kizuna/features/learning_support/controller/FlashcardDeckController.java`
- Test: `backend/src/test/java/com/kizuna/features/learning_support/FlashcardDeckControllerTest.java`

**Interfaces:**
- Consumes: `learner_flashcard_decks` table, `BusinessException`, `ResourceNotFoundException`.
- Produces: REST endpoints under `/api/learner/decks` (`GET`, `POST`, `PUT /{id}`, `DELETE /{id}`) operating without JWT using `LOCAL_OWNER_KEY = "local-owner"`.

- [ ] **Step 1: Write failing MockMvc tests in `FlashcardDeckControllerTest.java`**
  Test cases:
  - `listDecks_withoutAuth_usesLocalOwnerKey()`: verifies query uses `"local-owner"` and returns `200 OK`.
  - `createAndUpdateDeck_withoutAuth_succeeds()`: `POST /api/learner/decks` and `PUT /api/learner/decks/{id}` succeed with no `Authorization` header.
  - `parseCardsJson_whenMalformedOrNull_returnsEmptyList()`: verifies deck row with `cards_json = "not-json"` or `null` returns `cards: []` and `200 OK` (no 500).
- [ ] **Step 2: Run test to verify it fails**
  Run: `.\mvnw.cmd test -Dtest=FlashcardDeckControllerTest`
  Expected: FAIL (`FlashcardDeckController` not found).
- [ ] **Step 3: Implement `FlashcardDeckController.java`**
  Copy from `KizunaTutor`, remove `AuthenticatedUserHelper`, and replace owner resolution with `private static final String LOCAL_OWNER_KEY = "local-owner";`. Keep `ensureTable()` for resilience.
- [ ] **Step 4: Run test to verify it passes**
  Run: `.\mvnw.cmd test -Dtest=FlashcardDeckControllerTest`
  Expected: PASS.
- [ ] **Step 5: Commit**
  Run: `git add backend/ && git commit -m "feat: add no-auth FlashcardDeckController with local-owner"`

---

### Task 4: Frontend Shell, Local Assets & `apiClient` Cleanup

**Files:**
- Create: `frontend/package.json`, `frontend/server.js`
- Create: `frontend/components/study-layout/study-layout.js` (minimal sidebar + header with links to `/learning-support`, `/grammar`, `/kanji-dictionary`, `/flashcards`)
- Create: `frontend/js/apiClient.js`, `frontend/js/main.js`, `frontend/components/pagination/pagination.js`
- Create: `frontend/assets/vendor/xlsx.full.min.js` (local SheetJS bundle)
- Create: `frontend/styles/tailwind-built.css` + copy `frontend/styles/{variables,global,components,utilities,learning-support-common}.css`
- Test: `frontend/tests/offline-assets.test.mjs`

**Interfaces:**
- Consumes: Backend REST API on `http://localhost:8080`.
- Produces: `initStudyShell(activeKey)` in `study-layout.js`, clean `apiClient` without JWT/login redirects, local `xlsx.full.min.js` and `tailwind-built.css`, and Express/Node proxy `server.js` on port `3000`.

- [ ] **Step 1: Write failing test `frontend/tests/offline-assets.test.mjs`**
  Assert that `frontend/assets/vendor/xlsx.full.min.js` and `frontend/styles/tailwind-built.css` exist, and assert that `study-layout.js` and `apiClient.js` contain no references to `/login`, `accessToken`, or `isLockedToolPath`.
- [ ] **Step 2: Run test to verify it fails**
  Run: `node --test frontend/tests/offline-assets.test.mjs`
  Expected: FAIL.
- [ ] **Step 3: Create `frontend/server.js`, `study-layout.js`, cleaned `apiClient.js`, and bundle local `xlsx` + Tailwind CSS**
  - In `server.js`, keep only static serving + `/api/*` proxy to `http://127.0.0.1:8080` + route aliases for the 7 kept pages (default `/` -> `/learning-support`).
  - Download/bundle `xlsx.full.min.js` into `frontend/assets/vendor/` and build/save `tailwind-built.css` locally.
- [ ] **Step 4: Run test to verify it passes**
  Run: `node --test frontend/tests/offline-assets.test.mjs`
  Expected: PASS.
- [ ] **Step 5: Commit**
  Run: `git add frontend/ && git commit -m "feat: add minimal frontend shell and local offline assets"`

---

### Task 5: Copy & Wire the 7 Learning Pages + End-to-End Verification

**Files:**
- Copy & adapt: `frontend/pages/{learning-support,grammar,kanji-dictionary,flashcards,flashcards-detail,flashcards-study,flashcards-match}/*`
- Modify: `frontend/tests/offline-assets.test.mjs` (scan all 7 HTML files for external CDNs)
- Create: `frontend/tests/flashcard-excel.test.mjs`

**Interfaces:**
- Consumes: `initStudyShell`, `apiClient`, `xlsx.full.min.js`, `tailwind-built.css`, and backend REST endpoints from Tasks 2–4.
- Produces: Working 7-page local web app on `http://localhost:3000`.

- [ ] **Step 1: Write failing tests**
  - Extend `frontend/tests/offline-assets.test.mjs` to assert none of the 7 `pages/*/index.html` files contain `cdn.tailwindcss.com`, `cdn.jsdelivr.net`, `unpkg.com`, or `fonts.googleapis.com`.
  - Add `frontend/tests/flashcard-excel.test.mjs` testing the Excel row-mapping helper (2-column sheet, multi-column sheet, and skipping blank/empty rows).
- [ ] **Step 2: Run tests to verify they fail**
  Run: `node --test frontend/tests/offline-assets.test.mjs frontend/tests/flashcard-excel.test.mjs`
  Expected: FAIL.
- [ ] **Step 3: Copy & adapt the 7 pages**
  - Replace `initLearnerShell(...)` with `initStudyShell(...)` in each page's JS.
  - Replace `<script src="https://cdn.tailwindcss.com"></script>`, Google Fonts `<link>`, and SheetJS CDN `<script>` with local `/styles/tailwind-built.css` and `/assets/vendor/xlsx.full.min.js`.
  - Extract/export the Excel row-parsing function in `flashcards.js` (or `flashcard-excel-helpers.js`) so `flashcard-excel.test.mjs` imports and tests it directly.
- [ ] **Step 4: Run all automated tests (backend + frontend)**
  Run: `.\mvnw.cmd test` (in `backend/`) and `node --test frontend/tests/*.test.mjs` (in `frontend/`).
  Expected: All PASS.
- [ ] **Step 5: Live end-to-end verification on `localhost`**
  Start backend (`8080`) and frontend (`3000`). Verify via `curl`/browser:
  1. `GET /api/learner/topics` returns JLPT counts from Supabase.
  2. `GET /api/learner/grammar` and `GET /api/learner/kanji/search` return seeded data.
  3. `POST /api/learner/decks` + Excel import + `flashcards-study` + `flashcards-match` work without login.
- [ ] **Step 6: Final commit**
  Run: `git add frontend/ && git commit -m "feat: wire 7 learning pages with offline assets and tests"`
