# HUMZA CAREER OS — HCO 2.0 Launch Edition

**Tagline:** Your Career. Your Command.  
**Creator credit:** Made by Humza Warsi (Kryptic Slade) ✨✨  
**Release lane:** release/2.0-launch-edition  
**Android version target:** 2.0.0 (versionCode 4)  
**Status:** Development release branch; CI and device validation are release gates.

HCO is an offline-first Android career workspace. A feature is not complete merely because a screen or button exists: its behavior must be implemented, tested, and accurately described. This document separates source-level capabilities from release acceptance.

## Phase 1 — Product foundation

### Implemented in the current source branch
- Native Kotlin and Jetpack Compose Android application.
- White and emerald default palette, with Light, Dark and System appearance modes persisted.
- Animated welcome sequence and creator credit.
- Dashboard, five primary navigation destinations, responsive cards and guided empty states.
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

## Phase 3 — Security and multi-user architecture

### Current foundation
- Separate local workspaces with distinct app-private databases, preferences and AI-key namespaces.
- Optional workspace PIN protection and workspace switching.
- AI API keys encrypted at rest using Android Keystore.

### Still required
- Automated cross-workspace isolation tests for resumes, jobs, settings, credentials, notes and activity.
- Workspace rename, export, deletion and recovery behavior review.
- Encrypted backup and restore with integrity validation.
- Account authentication, server-side authorization and optional cloud synchronization are not implemented.
- No admin companion has access to private user records. Any future sharing must be consent-based and permission-scoped.

**Exit gate:** isolation tests and recovery tests pass; any cloud service is opt-in, least-privilege and independently security reviewed.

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
1. Finish the HCO 2.0 CI build and repair any failures.
2. Review Lint and regression test results.
3. Run the physical-device smoke checklist.
4. Close remaining Phase 2 defects and record limitations.
5. Advance to Phase 3 only after Phase 2's exit criteria are satisfied.
