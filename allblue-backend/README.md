# allblue · Neon PostgreSQL Database & REST API

Shared PostgreSQL schema, demo seed, Drizzle ORM layer, and Hono REST API for:
- **Consumer App (`allblue-android`)** — Family abroad (`Priya`) + Parent at home (`Kamala`)
- **Staff App (`Phase 2`)** — Paramedic / FHM (`Ananya`), Doctors, and Care Desk

> **Security rule:** Never embed `DATABASE_URL` inside the Android APK. Only `allblue-backend` connects to Neon.

## 1. Setup & Run

```powershell
cd allblue-backend
npm install
npm run db:setup     # applies schema + seeds demo data
npm run build
npm start            # listens on http://0.0.0.0:3001
```

## 2. Connect Your Phone or Emulator Locally

- **Physical phone over USB:**
  ```powershell
  & "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" reverse tcp:3001 tcp:3001
  ```
  The Android app (`AllblueApiClient`) connects to `http://127.0.0.1:3001` (or `http://10.0.2.2:3001` on the Android Emulator).

## 3. Environment Flags

In `allblue-backend/.env`:
- `DATABASE_URL` — Pooled Neon Postgres connection string (required)
- `DIRECT_DATABASE_URL` — Direct Neon Postgres connection string for `npm run db:migrate` / `npm run db:setup`
- `AUTH_SECRET` — Optional HMAC secret for short-lived signup tickets (defaults to a hash of `DATABASE_URL` in dev)
- `BREVO_API_KEY` & `BREVO_SENDER_EMAIL` — Brevo transactional API key + verified sender email (`BREVO_SENDER_NAME` defaults to `allblue`)
- `RESEND_API_KEY` — Resend API key for real Email OTP delivery (`https://resend.com/api-keys`, fallback if `BREVO_API_KEY` is unset)
- `RESEND_FROM_EMAIL` — Verified sender address (defaults to `allblue <onboarding@resend.dev>`)
- `MSG91_AUTHKEY` & `MSG91_TEMPLATE_ID` — MSG91 credentials for India `+91` SMS OTP delivery
- `AUTH_DEV_EXPOSE_OTP` — In non-production dev, returns `devCode` automatically when no live email/SMS provider delivered the OTP (or set to `"true"` to also echo `devCode` alongside live delivery)
- `ALLOW_DEMO_AUTH` — Enables `POST /api/auth/demo-login` unless set to `"false"`

## 4. API Endpoints

### Public & Auth
- `GET /health` — Server + Neon DB connectivity check
- `POST /api/auth/request-otp` — Issue 6-digit OTP challenge (phone or email)
- `POST /api/auth/verify-otp` — Verify OTP; returns Bearer `token` + `user` (`family`/`parent` only, rejects staff with `403`) or `needsProfile: true` + `signupTicket`
- `POST /api/auth/complete-signup` — Create consumer user + care circle and issue Bearer session `token`
- `POST /api/auth/demo-login` — One-tap sign-in for seeded `family` (`Priya Mehta`) or `parent` (`Kamala Mehta`)
- `GET /api/auth/me` — Validate `Authorization: Bearer <token>` and return active user + `circleId`
- `POST /api/auth/logout` — Revoke the current Bearer session
- `POST /api/invites/parent` — Create a 7-day Parent invite code + shareable link (`family` role only)
- `GET /api/invites/:code` — Preview invite details before Parent registration
- `POST /api/invites/accept` — Register the recipient strictly as `parent` into the Family's circle and issue a Bearer session

### Care Circle (`Authorization: Bearer <token>` required)
- `GET /api/circle` — Care circle snapshot scoped to the signed-in user's circle, with DPDP parent sharing redactions enforced server-side
- `POST /api/meds/toggle` — Upsert today's `dose_logs` row
- `POST /api/habits/toggle` — Toggle Blue Hour habit and create Bloom feed post on 3/3 completion
- `POST /api/consent` — Update DPDP `parent_consents` flags (`parent` role only; returns `403` for `family`)
- `POST /api/visits` — Book an extra visit into `care_visits`
- `POST /api/feed/:postId/heart` — Toggle heart reaction in `feed_hearts`
- `POST /api/sos` — Start, advance, or clear `sos_events`
- `POST /api/messages` — Send Family ↔ FHM message
