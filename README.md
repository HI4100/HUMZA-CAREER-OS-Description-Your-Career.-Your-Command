# HUMZA CAREER OS — HCO 2.0 Launch Edition

**Your Career. Your Command.**  
**Made by Humza Warsi (Kryptic Slade) ✨✨**

A native Android career command center with resume-first onboarding, job discovery, an application CRM and an approval-first application assistant.

## Active release branch

- Branch: release/2.0-launch-edition
- App version target: 2.0.0 (versionCode 4)
- Package: com.krypticslade.humzacareer
- Android: min API 26, compile / target SDK 35
- Source: HumzaCareerOS/

This is the current development release lane. Do not treat the branch as release-ready until its latest GitHub Actions run passes and the physical-device smoke test is recorded.

## What HCO 2.0 includes in source

- White and emerald default design; Light, Dark and System appearance.
- Animated welcome flow and full-screen dashboard/navigation.
- Resume-first onboarding with local PDF, DOCX and TXT extraction, plus guided resume creation.
- Two editable resume tracks, standard PDF export and job-specific AI-tailored resume drafts with editable PDF export.
- Public job-board discovery for Greenhouse, Lever and Ashby, user-configured RSS feeds, manual import, Android share import and external portal handoff.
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

It does not universally log in, fill every portal, bypass CAPTCHA or submit applications across LinkedIn, Internshala, Naukri or other websites. Choosing a portal in preferences does not connect an account. Direct submission requires a supported, authorized integration and explicit user approval.

## Build from an Android phone

The GitHub Actions workflow is phone-triggerable:

1. Open this private repository in GitHub Mobile or a browser.
2. Open Actions.
3. Select HUMZA CAREER OS - Android APK.
4. Run it on release/2.0-launch-edition, or push a source change to trigger a run.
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
