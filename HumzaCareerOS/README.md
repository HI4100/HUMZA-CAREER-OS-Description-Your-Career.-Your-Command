# HUMZA CAREER OS

**Your Career. Your Command.**  
**Made by Humza Warsi (Kryptic Slade) ✨✨**

A native Android career-management application, designed for five independent users in the master roadmap, with an offline-first core and phone-only cloud APK compilation.

## Current source baseline

This repository is an initial Android implementation, not yet the complete master product. The current implementation includes:

- Kotlin + Jetpack Compose Android application.
- Local SQLite opportunity/application tracker.
- Dashboard with local pipeline metrics.
- Portal launchers for selected job sources.
- Manual opportunity entry and editing.
- Android text Share target for importing job links/descriptions.
- Rule-based relevance estimates.
- Conservative risk-language flags.
- Two resume content tracks: Data Analytics / BI and Software QA / AI Operations.
- Local PDF resume export.
- Application statuses, notes and follow-up dates.
- Explicit submission confirmation gate.
- Offline interview question bank and skills checklist.
- Optional public HTTPS RSS/Atom import.
- WorkManager background sync and local follow-up notifications.
- CSV tracker export.
- Optional user-configured OpenAI-compatible AI endpoint, with the API key encrypted using Android Keystore.

See [`FEATURE-STATUS-MASTER.txt`](FEATURE-STATUS-MASTER.txt) for a strict inventory of implemented, partial and future features.

## Phone-only build

The private parent repository owns the active GitHub Actions workflow at `../.github/workflows/android-apk.yml`. From GitHub Mobile, open the parent repository's **Actions** tab, select **HUMZA CAREER OS - Android APK**, and tap **Run workflow** on `main`. After the run succeeds, download the artifact and install `HUMZA-CAREER-OS.apk` from the extracted ZIP.

The canonical Android source is browsable in this folder (`HumzaCareerOS/` in the parent repository). The parent workflow preserves and verifies the original source archive, applies the documented API compatibility fixes, then builds from this editable source tree on subsequent runs. You do not need to create another repository or upload source files manually.

See [`PHONE-ONLY-GUIDE.md`](PHONE-ONLY-GUIDE.md) for the install flow and [`docs/TEST-CHECKLIST.md`](docs/TEST-CHECKLIST.md) for validation.

## Build configuration

- Application ID: `com.krypticslade.humzacareer`
- Version: `1.1.0` (version code 2)
- Minimum Android: API 26 / Android 8.0
- Compile / target SDK: 35
- JDK: 17
- Android Gradle Plugin: 8.13.2
- Gradle: 8.13

The CI workflow uses Gradle directly after provisioning the pinned Gradle version, so it does not depend on the custom local `gradlew` downloader or a checked-in wrapper JAR.

## Free-cost boundaries

The local application does not require a hosted database, web hosting, a paid AI provider or a subscription. The optional AI feature uses a key and endpoint supplied by the individual user; the provider may charge for requests. Optional cloud synchronization is not included in this baseline. GitHub Actions has plan-dependent usage limits and artifact retention policies; check GitHub billing settings and prevent paid overages.

## Job source and auto-apply boundaries

The current baseline supports portal handoff, manual entry, Android text sharing and permitted public RSS/Atom feeds. It does **not** scrape every job portal or submit applications automatically across LinkedIn, Internshala, Naukri or the wider internet.

The master architecture calls for modular, permission-aware adapters. Each source must be integrated through an official API, an authorized partner interface, a permitted public feed/page method, or a user-approved browser handoff. CAPTCHA, login protections, platform restrictions and anti-bot controls must not be bypassed. A submission is recorded as submitted only after user confirmation and verifiable evidence.

## Data and privacy

- Current tracker records and settings are stored locally in the app's private storage.
- API key ciphertext is stored locally; its AES key is managed by Android Keystore.
- AI requests are sent only when the user triggers an AI action.
- CSV export is available in Settings.
- The app currently uses a **single local workspace**. Five-user isolation and cloud accounts are future work, not yet implemented.
- Export important data before uninstalling the app or changing devices. Android cloud backup is disabled in the current manifest.

## Quality and verification

The repository contains a GitHub Actions workflow that performs the first real Android build in the cloud. No APK is described as compiled until a successful workflow run has produced and verified the artifact. The local creation environment did not include Android SDK Platform 35, so this source package has not yet been device-tested here.
