# Phone-only APK delivery

HUMZA CAREER OS can be built from an Android phone using GitHub Actions. This repository does not require Android Studio on the phone.

## One-time repository setup

1. Create a **new private GitHub repository** named `HUMZA-CAREER-OS` at <https://github.com/new> and initialize it with a README.
2. Upload the project source files to the repository. The easiest bootstrap method is to upload the supplied `HUMZA-CAREER-OS-ANDROID-SOURCE.zip` to the repository root and add the workflow file at `.github/workflows/android-apk.yml` from the separate `GITHUB-BOOTSTRAP` bundle.
3. Open **Actions**, enable workflows if asked, choose **HUMZA CAREER OS - Android APK**, and tap **Run workflow**.
4. When the run succeeds, open its **Artifacts** section and download `HUMZA-CAREER-OS-Android-<run number>`.
5. Extract the downloaded artifact and install `HUMZA-CAREER-OS.apk`. Android may ask you to allow installation from the browser or file manager used for the download.

## Build details

The workflow uses JDK 17, Android SDK Platform 35, Build Tools 35.0.0 and Gradle 8.13, then runs unit tests, Android lint and `assembleDebug`. It verifies the APK signature and records package ID, version, source commit and SHA-256 in the build report.

## Updates and signing

The uploaded CI artifact is a debug APK. Debug signing is suitable for initial testing but must not be treated as a persistent release identity between clean runners. For stable update installs, configure a persistent release signing key through encrypted GitHub Secrets before building release APKs. Never upload the keystore or passwords into the repository. Export the local database before uninstalling or changing application signing identity.

## Important limitations

- This workflow compiles the code that is currently present. It does not implement the full future roadmap automatically.
- The current app baseline is local-first and single-workspace. Full multi-user isolation is not yet implemented.
- Current job-source support includes portal handoff, manual entry, Android text sharing and optional public RSS/Atom feeds. There is no universal job-board scraper or universal direct auto-apply integration.
- Final application submission must be permitted by the target platform and explicitly authorized by the user.
- Cloud builds require GitHub Actions to be available on the repository. Usage limits and billing policies can change; configure spending limits and check the account's included allowance.
