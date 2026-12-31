# Design Document: KizunaStudy (Personal Offline-Capable Japanese Learning App)

**Date:** 2026-12-31  
**Status:** Ready for Approval  
**Target Directory:** `C:\Users\Vuh26\.gemini\antigravity\scratch\KizunaStudy`  
**Source Reference:** `c:\Users\Vuh26\Desktop\Project\KizunaTutor`

---

## 1. Intent & Why

Extract a lightweight, standalone personal Japanese self-study web application from `KizunaTutor`. The user wants a smaller, focused app running on `localhost` for personal study, completely isolated from `KizunaTutor`'s database, passwords, and Supabase/Cloudflare accounts.

---

## 2. Goals, Non-Goals, and Anti-Goals

### Goals
- **Core Data & Isolation:** Use a brand-new, isolated Supabase PostgreSQL project (`mcerwgfutwidqjdvokbs`, configured via local gitignored `.env` with its own password) containing only 4 tables: `vocabularies`, `grammars`, `kanji_dictionary`, and `learner_flashcard_decks`.
- **Single-User, No-Login Experience:** Remove authentication/JWT/Spring Security completely. Opening the app goes straight to the learning tools. `FlashcardDeckController` uses a fixed `owner_key` (`"local-owner"`).
- **Lookup & Study:** Retain Vocabulary lookup (`learning-support`), Grammar lookup (`grammar`), and Kanji dictionary (`kanji-dictionary`).
- **Flashcards & Excel Import:** Retain deck management (`flashcards`, `flashcards-detail`), Excel (`.xlsx`) card import via SheetJS (`XLSX`), Flashcard flip study (`flashcards-study`), and Matching game (`flashcards-match`).
- **Zero External Network Dependencies in Learning Features:** Bundle frontend third-party assets locally (SheetJS `xlsx`, compiled Tailwind CSS, local font/icon fallbacks) and disable any runtime external CDN or API calls in backend/frontend.

### Non-Goals (Excluded or Deferred)
- **Deferred:** "Thêm chữ vào thẻ" (adding individual vocab/kanji/grammar entries directly from lookup pages into flashcard decks) is deferred to a future iteration.
- **Excluded Features:**
  - `kana-quiz` (Hiragana/Katakana typing practice)
  - `kanji-game` (Kanji rain typing minigame)
  - `handwriting-search` (Handwriting Kanji search)
  - `shodo-practice` (Shodo canvas practice)
  - `ai-writing`, `ai-reading` (AI-powered writing/reading)
  - `practice` (JLPT mock exams)
  - All tutor, learner-tutor connection, classroom, schedule, booking, payment (VNPay), notification, support ticket, and admin/staff/CS features.
  - Email (Brevo), Google OAuth2, Cloudflare R2 storage, and AI service integrations.

### Anti-Goals
- Never read from, write to, or share credentials with `KizunaTutor`'s Supabase database, Cloudflare R2 bucket, or `.env`.
- Never commit database passwords or `.env` files to version control.
- Never make external network calls to AI APIs, Google APIs, or external CDNs from the learning UI or backend services.

---

## 3. Constraints

- **Local Execution:** Runs on `localhost` (Backend Spring Boot + Frontend Node server).
- **Database:** Connects to the new Supabase PostgreSQL project (`mcerwgfutwidqjdvokbs`) via local `.env` (`DB_URL`, `DB_USERNAME`, `DB_PASSWORD`).
- **Data Migration:** Reuse `KizunaTutor`'s seed data (`vocabularies_seed.sql`, `grammars_seed.sql`, `kanji_dictionary_seed.sql` and/or Excel seeders `VocabExcelSeeder`, `KanjiExcelSeeder`).

---

## 4. Approaches Considered

### Approach 1: Extract & Trim Spring Boot + Frontend from KizunaTutor *(Selected)*
- **Description:** Create a new standalone project copying only the required `learning_support` backend modules and corresponding frontend pages from `KizunaTutor`. Strip out Spring Security/JWT, unused entities/controllers, and external API/CDN calls.
- **Tradeoffs:** Reuses ~90% of existing tested UI, search/normalization logic, and Excel import. Slightly heavier runtime (JVM + Node) than a pure Node rewrite, but much faster to build and lower risk.

### Approach 2: Rewrite Backend in Node.js (Express + `pg`) *(Rejected)*
- **Description:** Keep the frontend HTML/JS and rewrite all REST endpoints in Node.js.
- **Tradeoffs:** Lighter single-process runtime, but requires porting Java query logic, `KanjiReadingNormalizer`, and Excel seeders to JavaScript.

---

## 5. Architecture & Key Changes

### 5.1 Project Structure
New standalone repository at `C:\Users\Vuh26\.gemini\antigravity\scratch\KizunaStudy` with:
- `backend/` (Spring Boot 3.3.4, Java 17, Maven)
- `frontend/` (HTML/CSS/JS + Node `server.js` proxy)
- `database/` (SQL schema for the 4 tables + seed files)
- `.env` (gitignored, configured for Supabase project `mcerwgfutwidqjdvokbs`) and `.env.example`

### 5.2 Backend (`backend/`)
- **Dependencies (`pom.xml`):** Keep `spring-boot-starter-web`, `spring-boot-starter-data-jpa`, `postgresql`, `lombok`, `apache-poi` (for Excel seeders). Remove `spring-boot-starter-security`, `spring-boot-starter-oauth2-client`, `spring-boot-starter-mail`, `aws-sdk` (R2), `jjwt`, `thymeleaf`.
- **Controllers & Services:**
  - `VocabularyController` (`/api/vocabularies`, `/api/learner/vocabularies`)
  - `GrammarController` (`/api/grammars`, `/api/learner/grammars`)
  - `KanjiDictionaryController` (`/api/kanji`, `/api/learner/kanji`) — disable `hydrateSvgDataIfMissing` external CDN fetching so it never calls external URLs at runtime.
  - `FlashcardDeckController` (`/api/learner/decks`): remove `AuthenticatedUserHelper` / JWT requirement; hardcode `owner_key = "local-owner"`.
- **Removed:** `LearningToolAccessInterceptor`, `KanjiGameController`, handwriting stroke search endpoint, and all auth/user/tutor/classroom/payment/admin/AI controllers.

### 5.3 Frontend (`frontend/`)
- **Pages Kept (7 pages):**
  - `learning-support` (Vocabulary lookup)
  - `grammar` (Grammar lookup)
  - `kanji-dictionary` (Kanji lookup)
  - `flashcards`, `flashcards-detail`, `flashcards-study`, `flashcards-match`
- **Navigation & Auth Removal:**
  - Replace `learner-layout` with a lightweight single-user sidebar/header linking directly to Vocabulary, Grammar, Kanji, and Flashcards.
  - Update `apiClient.js` to remove JWT token headers, 401 login redirects, and access-lock checks.
- **Offline Hardening:**
  - Bundle `xlsx` (SheetJS) and compiled Tailwind CSS locally in `frontend/assets/` / `frontend/styles/` instead of loading from `cdn.tailwindcss.com` or external CDNs.

### 5.4 Database (`database/`)
- Schema script creating only:
  1. `vocabularies`
  2. `grammars`
  3. `kanji_dictionary`
  4. `learner_flashcard_decks`
- Execute schema & seed scripts against the new Supabase database (`mcerwgfutwidqjdvokbs`) and verify live end-to-end API + UI flows locally.

---

## 6. Builder Calls (Made on Your Behalf)
- **Project Location:** `C:\Users\Vuh26\.gemini\antigravity\scratch\KizunaStudy` (standalone directory outside `KizunaTutor`).
- **Local Ports:** `8080` for Spring Boot backend and `3000` for `frontend/server.js` proxy (matching `KizunaTutor` conventions).
- **Single-User Key:** `owner_key = "local-owner"` in `FlashcardDeckController`.
- **Credential Hygiene:** Supabase password will only live in the local gitignored `.env` file, never committed or hardcoded in source/docs.
