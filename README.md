# HUMZA CAREER OS

**Your Career. Your Command.**  
**Made by Humza Warsi (Kryptic Slade) ✨✨**

HUMZA CAREER OS (HCO) is a native Android, offline-first career workspace. This repository is the private project home for the Android source, build automation, QA records and release history.

## Build from an Android phone

1. Open this repository in GitHub Mobile or your browser.
2. Open **Actions**.
3. Select **HUMZA CAREER OS - Android APK**.
4. Choose **Run workflow** on the `main` branch.

Changes to the source archive fragments or the workflow also trigger a build automatically. GitHub-hosted runners perform the Android build; no local PC or Android SDK is required.

## Source archive

The original Android source ZIP is transferred as ten ordered Base64 fragments named `SOURCE_PART_01.txt` through `SOURCE_PART_10.txt`. They are transport files: do not edit them individually. The workflow concatenates them, verifies the SHA-256 and ZIP integrity, and then unpacks the project. The CI working copy receives two documented compatibility patches (see `CI_PATCHES.md`): the missing Compose vertical-scroll import and an API-27-qualified navigation-bar style resource. The Actions artifact includes both the original archive and a patched full-source ZIP corresponding to the built APK.

- Archive: `HUMZA-CAREER-OS-ANDROID-SOURCE.zip`
- Archive size: 52,716 bytes
- SHA-256: `8accaf1bbc33492137bf66614df074c17eacfe1595f84d47d68d6bea776d9f8d`
- Android application ID: `com.krypticslade.humzacareer`
- Current baseline version: `1.1.0 (versionCode 2)`

## Implemented baseline

- Native Kotlin and Jetpack Compose application shell.
- Local opportunity tracker and dashboard.
- Manual opportunity entry and Android share-sheet text import.
- Rule-based relevance signals and caution flags.
- Separate resume profiles for BI/Data Analytics and QA, with PDF export.
- Application status tracking, follow-up notes and explicit submission confirmation.
- Offline interview question bank and skills checklist.
- Optional RSS/Atom feed import, background sync scheduling and notifications.
- CSV export.
- Optional user-configured OpenAI-compatible endpoint; the API key is protected with Android Keystore.

## Not yet implemented — roadmap

The following remain roadmap work and must not be treated as available features: five-user account/data isolation, cloud account sync, full ATS scoring, broad native job-board adapters, general-purpose authorized application submission integrations, universal autofill/auto-apply, email intelligence, stipend comparison, verified company intelligence integrations and a full integrations marketplace.

Automatic application submission is not enabled by this baseline. Any future submission feature must require explicit user authorization and report only confirmed outcomes.

## Roadmap

See [`docs/MASTER-ROADMAP.md`](docs/MASTER-ROADMAP.md) for the phased plan, feature boundaries and release gates beyond the 1.1 foundation.

## Build and signing status

The first CI run is the verification gate. An APK is considered built only after GitHub Actions completes successfully and the APK is present and signature-verified in the run artifact. The initial CI output is a **debug-signed APK**, not a production release.

A stable release keystore has not been configured. Do not share signing passwords or keystore files in chat or commit them to this repository. A future release workflow must use GitHub encrypted secrets and a user-controlled backup of the keystore.

GitHub Actions usage is subject to the account's plan and usage limits. No paid services, billing changes or cloud infrastructure are configured by this repository. The optional AI endpoint may have separate charges from its provider.

## Project layout

The Android application source is contained in the verified source archive. The workflow rebuilds it on an ephemeral GitHub-hosted runner and retains the APK, source archive and build report as a short-lived Actions artifact.
