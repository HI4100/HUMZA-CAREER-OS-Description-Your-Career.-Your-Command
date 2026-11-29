# HUMZA CAREER OS — HCO 4.0.1 Release Candidate

**Your Career. Your Command.**  
**Made by Humza Warsi (Kryptic Slade) ✨✨**

A native Android career command center with resume-first onboarding, job discovery, an application CRM and an approval-first application assistant.

## Active release branch

- Branch: release/4.0.1-ui-notification-fixes
- App version target: 4.0.1 (versionCode 7)
- Package: com.krypticslade.humzacareer
- Android: min API 26, compile / target SDK 36
- Source: HumzaCareerOS/

Baseline Phase 3 CI run #131 passed. Latest HCO 4.0.1 run #153 also passed: 35 unit tests, zero failures, Android Lint, APK verification and artifact upload. HCO-MAIN is provisioned with per-user RLS and no anonymous table access. Physical-device smoke testing and live account/provider acceptance remain before public release.

## What HCO 4.0.1 includes in source

- White and emerald default design; Light, Dark and System appearance.
- Animated welcome flow and full-screen dashboard/navigation.
- Resume-first onboarding with local PDF, DOCX and TXT extraction, plus guided resume creation.
- Two editable resume tracks, standard PDF export and job-specific AI-tailored resume drafts with editable PDF export.
- Public job discovery through Youth4work, Jobicy, Remotive and Remote OK, supported Greenhouse / Lever / Ashby boards, RSS and manual/share imports.
- Supabase multi-user accounts and optional cloud sync for application and interview records, protected with RLS.
- Dedicated interview tracking and notifications.
- Youth4work OAuth connection with visible granted scopes, explicit approval for individual applications, user-confirmed resume upload to its profile, native provider auto-apply controls and provider application-history sync.
- A Platform Connections & Permissions Centre with account-creation guidance and a clear explanation of which services offer real HCO authorization versus official-page handoff.
- Profile-aware match estimates, resume-to-job keyword coverage and conservative risk indicators.
- INR stipend normalization for clearly labeled amounts and pay periods.
- Company/listing source signals and warnings.
- Local application CRM with pipeline statuses, notes, follow-ups and submission-evidence controls.
- AI-assisted cover letters and job-specific application answer packs through a user-configured provider.
- Offline interview preparation, skills checklists and optional AI coaching.
- Career analytics and user-approved local email-message classification.
- Follow-up and near-term deadline reminders.
- Android Autofill assistance for compatible name, email and phone fields.
- Local workspaces, CSV export and Android Keystore-backed AI key storage.

For the authoritative inventory of implemented, limited and missing features, read HumzaCareerOS/FEATURE-STATUS-MASTER.txt. For phase gates, read docs/MASTER-ROADMAP.md.

## Automation boundaries

The application assistant prepares an application pack, offers Android Autofill where supported, opens the saved official application URL and records the result only after user confirmation and evidence.

Only Youth4work is directly integrated for submission in this branch: HCO connects through provider OAuth, asks separately before each job, and marks Submitted only after provider confirmation. This is not bulk auto-apply. Other portals remain official-page handoffs; no CAPTCHA or login protection is bypassed.

## Build from an Android phone

The GitHub Actions workflow is phone-triggerable:

1. Open this private repository in GitHub Mobile or a browser.
2. Open Actions.
3. Select HUMZA CAREER OS - Android APK.
4. Run it on release/3.0-security-multiuser, or push a source change to trigger a run.
5. Inspect the completed run. Download the APK, source archive, build report, JUnit results and Android Lint report from its artifact.

GitHub-hosted runners build the Android project; no local Android SDK or always-on server is required.

## Signing and privacy

- CI currently produces a debug-signed APK. It is not a production Play Store release.
- Production signing requires a release keystore controlled and backed up by the owner. Never share its password or commit the key.
- Profile, resume and CRM data are stored in app-private local workspaces.
- AI keys are encrypted through Android Keystore. AI requests are sent only when the user invokes an AI action; the configured provider may charge.
- Email intelligence analyzes text the user pastes or shares. It does not read an inbox.
- Local workspace PINs do not create cloud accounts or server-side identity.

## Release acceptance

A successful APK build is necessary but not sufficient. Phase acceptance requires passing tests, Lint/security review, physical-device installation and smoke checks, accurate release documentation and verified production signing.


## HCO 4.0 final phase

- Separate admin console source: `admin/` (see `admin/README.md`).
- Admin and shared job-quality schema is applied to HCO-MAIN; RLS and privileges prevent self-promotion and keep candidate data out of the admin plane.
- Candidate app imports approved shared listings when signed in; local public feeds continue to work offline.
- Platform capability boundaries: `docs/PLATFORM-CAPABILITY-MATRIX.md`.
- Static admin hosting and initial owner allow-list provisioning are still deployment steps.


## HCO 4.0.1 release-candidate repairs

- Safe-area insets on welcome, onboarding and workspace unlock screens.
- Onboarding pages begin at the top and keep first-step resume actions visible.
- New unified HCO H-and-growth-arrow mark across launcher, splash, in-app logo and monochrome notifications.
- Actionable notifications open Discover or Pipeline directly.
- Background public-job import waits for completed onboarding and profile roles/skills; its initial run is delayed to avoid a noisy, unfiltered first-launch import.
- See `HumzaCareerOS/FEATURE-STATUS-MASTER.txt` for capability limitations and release gates.


HCO 4.0.1 now compiles and targets Android API 36 to satisfy Google Play's new-app/update submission requirement effective 31 August 2026.
