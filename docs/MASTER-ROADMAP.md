# HUMZA CAREER OS — HCO 3.0 Security & Multi-user Edition

**Tagline:** Your Career. Your Command.  
**Creator credit:** Made by Humza Warsi (Kryptic Slade) ✨✨  
**Release lane:** release/3.0-security-multiuser  
**Android version target:** 3.0.0 (versionCode 5)  
**Status:** Phase 3 source, backend and CI are in place; physical-device, account-isolation and provider validation remain release gates.

HCO is an offline-first Android career workspace. A feature is not complete merely because a screen or button exists: its behavior must be implemented, tested, and accurately described. This document separates source-level capabilities from release acceptance.

## Phase 1 — Product foundation

### Implemented in the current source branch
- Native Kotlin and Jetpack Compose Android application.
- White and emerald default palette, with Light, Dark and System appearance modes persisted.
- Animated welcome sequence and creator credit.
- Dashboard, six primary navigation destinations, responsive cards and guided empty states.
- Resume-first onboarding: upload PDF, DOCX or TXT and extract text locally; review detected fields before saving.
- Guided resume creation when no resume is available.
- Role and work-style choices through selectable controls.
- Profile editing, two resume tracks and local PDF export.
- Local settings, private workspaces and a phone-triggered cloud build workflow.

### Phase 1 acceptance still required
- Latest CI run must pass unit tests, Android Lint and APK assembly.
- Verify onboarding persistence, resume import, settings, navigation and error states on a physical Android device.
- Review accessibility, text scaling, touch targets and remaining Lint findings.
- Do not mark Phase 1 release-accepted until these checks are recorded.

## Phase 2 — Complete career intelligence

### Implemented in the current source branch
- **Job discovery:** manual entry, Android share import, user-configured public RSS/Atom feeds, supported Greenhouse, Lever and Ashby public career boards, plus external portal search handoff.
- **Job intelligence:** profile-aware matching estimates, source provenance, duplicate URL checks and payment-language caution flags.
- **Resume Studio:** locally imported PDF/DOCX/TXT content, two editable resume tracks, standard PDF export, job-specific AI-tailored resume drafts with editable PDF export, tailored cover letters and generated application answer packs.
- **Application CRM:** local SQLite opportunity records, application stages, notes, follow-up dates, submission-evidence gate and activity logging.
- **Interview preparation:** offline question bank, skill checklist and optional AI-assisted practice / skill-gap coaching.
- **Company signals:** saved URL domain, board-source indicator, disclosure warnings and payment-risk prompts.
- **Salary intelligence:** extracts clearly INR-denominated compensation with an explicit daily, weekly, monthly or annual period and normalizes it to an approximate monthly value.
- **Email intelligence:** local message classifier for application receipt, assessment, interview, offer and rejection updates; previews the suggested CRM change and requires user approval.
- **Career analytics:** CRM totals, recorded response milestones, average match estimate and resume-to-job keyword coverage.
- **Notifications:** daily follow-up checks and reminders for job deadlines within the next three days.
- **Application preparation:** creates editable cover-letter and common-answer drafts using the candidate profile, saves preparation notes, offers Android Autofill for supported standard fields, and opens the saved official application URL.

### Phase 2 capability boundaries
- The Greenhouse, Lever and Ashby connectors read public company career-board endpoints. Other portals are opened for user-led search and application.
- Public-board discovery is not universal scraping. No login, CAPTCHA, bot-check or platform restriction is bypassed.
- Platform selections are preferences, not connected accounts.
- Direct external submission is not implemented for the listed portals. A real submission must be completed externally and confirmed with evidence, or completed through a future supported and authorized integration.
- Android Autofill only offers saved name, email and phone values when a form exposes compatible standard fields and the user enables HCO as the Android Autofill provider.
- Email intelligence analyzes text the user pastes or shares. It does not read an inbox or connect to Gmail/Outlook.
- Company signals are review aids, not independent legal-entity, recruiter or employer verification.
- Compensation normalization currently supports clearly INR-denominated amounts and recognized pay periods. It does not convert foreign currencies or infer missing periods.
- Resume-to-job keyword coverage is not a proprietary ATS score and does not guarantee eligibility.
- AI features require an endpoint and key configured by the user. The AI provider may charge for requests; prompts are sent only when the user invokes an AI action.

### Phase 2 acceptance still required
- Unit tests for all new classifiers, normalization and matching logic must pass.
- Exercise the public job-board import and duplicate handling with real supported boards.
- Validate tailored content against several representative resumes and job descriptions; ensure no unsupported qualifications are introduced.
- Verify CRM transitions, email approval, evidence requirements, notification behavior and Autofill on device.
- Run Android Lint and review security / privacy findings.
- Do not mark the phase accepted while any advertised feature is broken or unverified.

## Phase 3 — Security, multi-user accounts and career continuity

### Implemented in the Phase 3 source branch
- Workspace-specific Supabase email/password sign-up, sign-in, sign-out and password-reset request.
- Supabase token refresh and workspace-specific Android Keystore AES-GCM encrypted refresh-token storage.
- SQL migration for user-owned application and interview tables with RLS policies binding every row to auth.uid().
- Optional cloud sync of application/job and interview records, stable cross-device IDs, timestamps, soft-delete tombstones, conflict comparison and 12-hour network-aware background sync.
- Local SQLite remains available offline. Original resume files and extracted resume text stay on-device and are not uploaded.
- Dedicated Interviews destination: schedule and manage interviews, link them to applications, store meeting details, interviewer, preparation notes, feedback and outcomes, mark completed and open secure meeting links.
- Daily worker checks interviews due within 24 hours, follow-ups and job deadlines.
- Multi-source public discovery from Youth4work, Jobicy, Remotive and Remote OK, plus saved Greenhouse, Lever and Ashby boards and user-configured RSS feeds.
- Public-source attribution, original listing links, deduplication, profile match estimates, caching, four-page Youth4work results and periodic refresh.
- Platform Connections & Permissions Centre with account-setup instructions for LinkedIn, Indeed India, Naukri, Internshala, Foundit and Wellfound, plus honest capability labels for candidate portals versus employer-side ATS APIs.
- Youth4work OAuth 2.1 authorization-code + PKCE discovered from the provider's protected-resource metadata, dynamic client registration, encrypted tokens per workspace, token refresh and displayed granted scopes.
- Explicitly approved one-job Youth4work application through the provider apply_job API; HCO records Submitted only when the provider confirms applied=true.
- User-selected PDF, DOC, DOCX or TXT resume upload to the signed-in Youth4work profile after a separate confirmation; file size capped at 5 MB.
- Sync of the signed-in user's Youth4work application history into the HCO pipeline with provider confirmation evidence.
- Optional change to Youth4work's own native auto-apply setting after a second explicit confirmation; this is provider-controlled and separate from HCO's one-job approval flow.

### Capability boundaries and owner setup still required
- "All jobs" cannot be guaranteed. HCO aggregates the supported public feeds and saved sources. Private portals, closed listings, login-only search and unsupported boards are excluded.
- HCO direct submission is implemented only for the authorized Youth4work path. Other candidate portals use official employer pages, optional Android Autofill and user-confirmed evidence. Employer ATS APIs for Greenhouse, Lever and Ashby need employer-issued integration access; a candidate portal login does not grant those keys.
- LinkedIn Apply Connect is limited to approved partners and Indeed Apply is an employer/ATS integration, not an open candidate OAuth permission.
- HCO's direct Youth4work apply is one job per action and requires a separate user confirmation; the provider documents a cap of 25 applications per rolling 24 hours.
- The separate Youth4work native auto-apply setting may let the provider apply using its own profile matching, so HCO presents its own confirmation before enabling or disabling it. This does not grant access to other platforms.
- Dedicated `HCO-MAIN` Supabase project is provisioned in Mumbai region (`ap-south-1`); the PTJ project remains separate. The previously empty `PERFECTISM` project is paused (not deleted) to respect the Free-plan two-active-project limit.
- Both migrations are applied: `hco_phase3_multiuser` and `hco_phase3_rls_initplan_fix`. The two public tables have RLS enabled, per-user ownership policies, and anonymous table privileges revoked.
- The Android build defaults to HCO-MAIN's URL and public publishable key. Local override properties are `HCO_SUPABASE_URL` and `HCO_SUPABASE_PUBLISHABLE_KEY`. Never embed a secret/service-role key.
- Security advisor reports no findings. Performance advisor's remaining notes are unused-index informational notices before any production traffic.
- Confirm Supabase email verification and password-reset settings; create a real test user before production use.
- Test RLS using two accounts: each must be unable to read, update or delete the other's data.
- Test two-device sync, tombstones, concurrent edits, token refresh, offline recovery and sign-out.
- Test Youth4work OAuth, granted scopes, selected-resume upload, native auto-apply enable/disable, job search, one approved application and provider-history sync using the owner's own account.
- Workspace export/recovery, encrypted full-device backup and account deletion/recovery are not completed.

**Exit gate:** CI tests, Android Lint and APK verification pass (run #131 currently green); SQL and RLS are live; two-account RLS and two-device tests pass; provider OAuth/apply has been tested; no high-severity security issue remains.

## Phase 4 — Quality assurance and public release

### Required release work
- Full unit and integration test suite.
- Database migration, duplicate-import, backup and recovery tests.
- Android Lint review and dependency/security checks.
- Performance, accessibility and UI validation.
- Physical-device installation and smoke testing.
- Crash, error and offline behavior review.
- User-controlled production signing key and verified release signing.
- Versioned APK, source archive, hashes, build report and release notes.
- App icon, screenshots, privacy policy and store disclosures.
- Installation guide and final feature/limitation report.

**Exit gate:** no known critical or high-severity defects, all required tests pass, production signing is verified and physical-device acceptance is recorded.

## Development rules
1. Work on the release branch; do not destabilize main.
2. Preserve working features and data compatibility.
3. No placeholder controls marked as complete.
4. No fabricated jobs, credentials, qualifications or submission confirmations.
5. No uncontrolled mass applications or unauthorized portal automation.
6. No unnecessary paid infrastructure or billing changes.
7. Keep the Android-phone-first build and testing workflow.
8. Never share the release keystore or its password in chat.

## Current next actions
1. Run Phase 3 unit tests, Android Lint and debug APK assembly on release/3.0-security-multiuser.
2. Apply the Supabase migration and add the public project URL and anon key locally.
3. Verify Youth4work OAuth, search, one-job apply and application-history sync with the account owner.
4. Run two-account RLS isolation and two-device sync tests.
5. Complete physical-device regression, export/recovery and privacy review.
6. Configure production signing only with the owner's locally held release keystore.
