# HUMZA CAREER OS — Project Status

**Updated:** 29 November 2026  
**Active branch:** release/4.0.1-ui-notification-fixes  
**Version target:** 4.0.1 / versionCode 7 / targetSdk 36  
**Package:** com.krypticslade.humzacareer

## Source work completed in this branch
- Added local salary normalization, resume-to-job keyword coverage, company/listing evidence signals and application-email classification.
- Added Career Studio Insights with CRM analytics, resume matching, INR stipend insights, company warnings and an approval-gated email-to-CRM workflow.
- Expanded Resume Studio with job-specific tailored resume drafts and PDF export; expanded the application queue with AI-assisted cover letters and common application-answer packs.
- Added explicit save-and-review behavior before opening the employer's official application page.
- Added daily reminders for upcoming job deadlines as well as application follow-ups.
- Added persisted Light, Dark and System appearance modes.
- Improved onboarding and career-discovery type sizes and touch-target heights.
- Updated application-assistant labels to distinguish saved preferences from actual connected portal accounts.
- Added unit tests for salary parsing, message classification, resume keyword matching and company-warning semantics.
- Updated the HCO 2.0 roadmap and feature-status documentation.

## Capabilities that remain limited
- Job discovery now includes public Youth4work, Jobicy, Remotive and Remote OK feeds, saved Greenhouse / Lever / Ashby boards, RSS and manual/share imports; it is not a complete index of the internet.
- HCO has a platform permissions and account-setup guide for LinkedIn, Indeed India, Naukri, Internshala, Foundit and Wellfound.
- A connected Youth4work account supports explicit per-job submission, application-history sync, user-selected resume upload and a separately confirmed provider-native auto-apply setting.
- Direct submission to other candidate portals is not implemented. Greenhouse, Lever and Ashby submission endpoints require employer-side API credentials; LinkedIn Apply Connect is partner-restricted and Indeed Apply is an employer/ATS integration.
- Android Autofill supports standard name, email and phone fields where the target form exposes compatible hints and the user enables HCO.
- Email intelligence is user-pasted/shared text; no inbox connection is present.
- Company signals do not independently verify an employer or recruiter.
- Salary intelligence currently normalizes clearly INR-denominated compensation with a recognizable period.
- AI content requires a user-configured provider and may incur third-party charges.

## Phase and release state
- Phase 1: core foundation exists in source; latest CI and physical-device acceptance are still required.
- Phase 2: career-intelligence source is implemented; prior Phase 2 CI passed. Physical-device acceptance and regression review remain.
- Phase 3: source includes Supabase email/password accounts, workspace-scoped encrypted sessions, optional RLS-protected sync of applications/interviews, multi-source job feeds, Youth4work OAuth and approval-gated single-job application, provider history sync, interviews and reminders. Dedicated HCO-MAIN project provisioned in ap-south-1; both migrations applied; tables, per-user policies and no-anonymous grants verified. Supabase security advisor returned no findings. GitHub Actions run #131 passed 35 unit tests, Android Lint, APK verification and artifact upload. Two-account/two-device testing and live provider validation remain.
- Phase 4: not accepted. Production signing, full QA, backup/restore, physical-device tests and final release gates remain.

## Historical baseline
The earlier 1.1.0 build (versionCode 2) passed its recorded baseline CI with eight tests, Android Lint and debug APK assembly. That historical success does not verify the 2.0.0 source changes in the active release branch.

## Immediate release checks
1. Install the current Phase 3 APK on a physical Android phone and complete the smoke checklist.
2. Create two test accounts and verify each account cannot read or mutate the other's application/interview records.
3. Test cloud sync, tombstones, token refresh, offline recovery and sign-out across two devices.
4. Test Youth4work OAuth, granted scopes, resume upload, provider-native auto-apply toggle, one-job approval and history sync.
5. Keep the build debug-signed until the owner safely configures a production signing key.


## HCO Phase 4 — final hardening checkpoint

- Separate `admin/` web console committed: login, admin allow-list gate, shared listings moderation, source registry, feed run dashboard and governance/privacy view.
- HCO-MAIN Phase 4 schema applied: `hco_admin_members`, `hco_job_sources`, `hco_global_listings`, `hco_source_runs`, `hco_moderation_events`.
- RLS hardening: admin membership is self-readable only; no client insert/update/delete privilege on admin allow-list; candidates can read only approved non-expired global listings; admins are allow-listed.
- Supabase security and health advisors return no findings. Performance advisor reports unused indexes only (expected before production traffic).
- Candidate Android source now imports approved global catalogue records into local discovery when the user is signed in; local discovery remains available if cloud fetch fails.
- Platform capability matrix committed. Youth4work is the only currently implemented candidate-side direct-submit API; other providers use official handoff until they authorize candidate APIs.
- Remaining release gates: new Android CI, admin static hosting, initial owner allow-list row, source ingestion worker and device/account acceptance.


## HCO 4.0.1 — user-recorded release-blocking fixes

- Video review showed first-run onboarding content behind the status bar and the first-step actions out of view. Welcome, onboarding and unlock screens now apply Compose safe-drawing insets; the first-step actions are pinned outside the scroll region and each step starts at scroll offset zero.
- Replaced the placeholder lettermark with a consistent HCO emerald growth-arrow mark and dedicated monochrome notification artwork; Android 12+ splash branding uses the same mark.
- Notification taps now open the matching app destination. Notifications use stable IDs rather than generating a new notification on every refresh.
- Root cause of the early 244-listing alert: periodic work was scheduled during Activity cold start, before onboarding/profile setup. Work is now scheduled only once a workspace is onboarded; global imports also check onboarding and profile roles/skills, and periodic discovery has an initial delay.
- The count is imported listing entries across workspaces, not submitted job applications. URL duplicates are skipped within each workspace.
- Release status: candidate only until the 4.0.1 CI run passes and physical-device acceptance confirms layout, icon, notification tap, profile-scoped discovery, auth isolation and Youth4work OAuth/apply. Production signing and admin hosting remain separate release gates.

- Google Play's new app and app-update submission policy now requires target API 36 or higher (effective 31 August 2026); HCO's release candidate is updated accordingly.

- HCO 4.0.1 CI run #153 passed on 29 November 2026: 35 unit tests, zero failures/errors/skips, Android Lint, APK verification and artifact upload. It is still a debug-signed test APK pending physical-device acceptance and production signing.
