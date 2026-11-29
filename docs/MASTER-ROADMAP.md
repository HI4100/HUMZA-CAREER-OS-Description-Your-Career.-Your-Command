# HUMZA CAREER OS — Master Roadmap

**Product:** HUMZA CAREER OS (HCO)  
**Tagline:** Your Career. Your Command.  
**Creator credit:** Made by Humza Warsi (Kryptic Slade) ✨✨  
**Roadmap baseline:** 29 November 2026

This roadmap tracks the gap between the current Android baseline and the larger HCO vision. A feature is not marked complete until code exists, tests cover its critical behavior, and the corresponding build or device check passes.

## Current release lane — 1.1 foundation

**Status: source archive and cloud build workflow present; first green CI build is still the release gate.**

- Kotlin + Jetpack Compose app shell with the black/emerald theme.
- Local opportunity tracker, dashboard metrics, search and status flow.
- Manual entry and Android share-sheet text import.
- Basic rule-based relevance and caution indicators.
- Two resume content tracks with local PDF export.
- Follow-up tracking, reminders and notification scheduling.
- Offline interview preparation and skills checklist.
- RSS/Atom feed import and CSV export.
- Optional user-supplied OpenAI-compatible endpoint; credentials protected by Android Keystore.
- Phone-triggered GitHub Actions workflow to test, lint, build, verify and package the debug APK.

## Release 1.2 — reliability and data safety

1. Add unit tests for application status rules, match scoring and risk-language rules.
2. Add explicit SQLite schema migrations and database integrity tests.
3. Add duplicate-import handling, robust URL normalization and import error reporting.
4. Add export/restore validation, safe file handling and a clear data-loss warning.
5. Review notification permission flows and Android 8–15 behavior.
6. Resolve all lint errors; review and either fix or document remaining warnings.
7. Add automated accessibility checks for labels, contrast and tap-target sizing.

**Exit gate:** tests pass, lint has no errors, APK builds, and a manual install/smoke test is recorded.

## Release 1.3 — independent workspaces

1. Create up to five local user workspaces with separate databases or strictly scoped storage.
2. Add explicit workspace creation, switch, rename, export and deletion flows.
3. Ensure opportunity records, resumes, notes, preferences and AI settings never leak across workspaces.
4. Add optional app lock and privacy-safe notification previews.
5. Add tests proving workspace isolation and safe workspace deletion.

**Exit gate:** cross-workspace isolation tests pass; migration and backup/restore are verified.

## Release 1.4 — job discovery and opportunity intelligence

1. Build a source-adapter interface with source provenance, timestamps and freshness.
2. Support manual entry, Android share import and permitted public RSS/Atom feeds first.
3. Add official APIs/authorized partner sources only where available and permitted.
4. Add deduplication, salary/stipend normalization, deadline parsing and source reliability markers.
5. Add explainable match scoring against the selected resume profile and skill evidence.

**Boundary:** no CAPTCHA bypass, credential harvesting, anti-bot evasion or unsupported scraping. No invented job listings.

## Release 1.5 — Resume Studio and ATS preparation

1. Add structured resume sections with editable experience, education, projects and skills.
2. Add PDF export templates and formatting validation.
3. Add DOCX import/export only with a reliable parser/exporter and tests.
4. Build transparent job-description keyword mapping and gap analysis.
5. Keep ATS scores labeled as estimates, with the matching evidence visible.

## Release 1.6 — company, stipend and offer intelligence

1. Track company research sources and verification dates.
2. Distinguish verified facts, source statements, user notes and model-generated suggestions.
3. Compare stipend, duration, payment schedule, work mode, costs and contract terms.
4. Detect risk language as a review prompt, not a definitive fraud verdict.
5. Keep a source-linked offer decision record.

## Release 1.7 — application CRM and communications

1. Add a calendar view, interview schedule and reminder controls.
2. Add email integration only through user-authorized provider connections.
3. Parse application/interview updates with preview and user approval before saving.
4. Record submission evidence only when the user confirms a real submission.
5. Add explicit consent and disconnect/delete controls for every integration.

## Release 1.8 — AI workspace and career agents

1. Add reusable, user-editable AI workflows for resume review, job analysis and interview practice.
2. Add provider configuration profiles, request history and token/cost visibility where provider data supports it.
3. Add safe local fallback behavior when the AI provider is unavailable.
4. Label generated content and require review before any external action.
5. Keep API keys encrypted at rest; never commit credentials or logs containing secrets.

## Release 1.9 — release engineering and optional sync

1. Add persistent release signing only after the owner creates and safely backs up a keystore.
2. Store signing values only as GitHub encrypted secrets; never upload the keystore to Git.
3. Create reproducible versioned release artifacts with hashes and build provenance.
4. Evaluate optional sync after the local multi-workspace model is stable.
5. Do not create paid infrastructure or enable billing without explicit approval.

## Global release gates

- **Truthfulness:** no feature is advertised before implementation and verification.
- **Build:** GitHub Actions unit tests, Android lint and APK assembly pass.
- **Security:** no secrets in source, logs or exported diagnostic reports.
- **Privacy:** users can see, export and delete their local data.
- **Control:** external submissions and integrations require explicit user approval.
- **Compatibility:** API 26 minimum and supported Android versions are checked on real devices.
- **Phone-first:** a user can trigger builds and retrieve artifacts from GitHub Mobile.

## Next active actions

1. Complete the first physical-device installation and smoke test using `docs/INSTALL-AND-SMOKE-TEST.md`; record device model, Android version and results.
2. Add SQLite schema migration, duplicate-import, backup/restore and workspace-isolation tests.
3. Review the 21 legacy lint warnings from the first clean baseline; prioritize accessibility, security and Android compatibility findings before cosmetic modernization.
4. Design the five-workspace boundary model and cross-workspace access tests before adding cloud sync.
5. Evaluate stable release signing only after the owner has a secure, backed-up keystore and explicitly approves GitHub encrypted-secret setup.
