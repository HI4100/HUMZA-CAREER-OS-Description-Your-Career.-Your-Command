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

The project includes a GitHub Actions workflow at `.github/workflows/android-apk.yml`.

The workflow uses GitHub-hosted runners to install JDK 17, Android SDK Platform 35, Build Tools 35.0.0 and Gradle 8.13, then runs unit tests, Android lint and `assembleDebug`. It verifies the generated APK and uploads the APK, source archive and build report as a seven-day artifact.

**No Android Studio, PC, local SDK, ADB or Termux is required to compile the project.** The user does need a GitHub account and a new repository where Actions are enabled.

### Quick setup from an Android phone

1. Create a new **private** repository named `HUMZA-CAREER-OS` at <https://github.com/new>. Initialize it with a README.
2. Upload this project to the repository, including the `.github/workflows/android-apk.yml` file.
3. Open the repository's **Actions** tab, select **HUMZA CAREER OS - Android APK**, and tap **Run workflow**.
4. When the workflow succeeds, open its artifact and download the APK bundle to the phone.
5. Extract the artifact and install `HUMZA-CAREER-OS.apk`. Android may ask permission to install apps from the browser or file manager.

For the easiest two-file bootstrap method, use the separate `HCO-GITHUB-BOOTSTRAP.zip` supplied with this release. It contains the project source ZIP plus a workflow designed to unpack that source archive in GitHub Actions. Upload the source ZIP to the repository root and place its workflow file at `.github/workflows/android-apk.yml`.

See [`PHONE-ONLY-GUIDE.md`](PHONE-ONLY-GUIDE.md) for the full procedure.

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
