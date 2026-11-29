# Phone-only APK delivery

HUMZA CAREER OS is managed in this private GitHub repository:

https://github.com/HI4100/HUMZA-CAREER-OS-Description-Your-Career.-Your-Command

You do not need Android Studio, a PC, Android SDK, ADB or Termux to trigger a cloud build.

## Build from GitHub Mobile

1. Open the repository above in GitHub Mobile.
2. Open the **Actions** tab.
3. Select **HUMZA CAREER OS - Android APK**.
4. Tap **Run workflow** and keep the branch set to `main`.
5. Wait until the run shows a green **Success** result.
6. Open that run's **Artifacts** section and download `HUMZA-CAREER-OS-Android-<run number>`.
7. Extract the artifact with the phone's Files app and tap `HUMZA-CAREER-OS.apk` to install it.
8. If Android asks, allow the browser or Files app to install apps from that source, then return to the installer.

The build workflow reconstructs and verifies the original source archive, then builds from the editable `HumzaCareerOS/` source folder. Changes in that folder or the parent build workflow trigger a new run automatically.

## Build details

The workflow uses JDK 17, Android SDK Platform 35, Build Tools 35.0.0 and Gradle 8.13. It runs JUnit tests, Android Lint and `assembleDebug`, verifies the APK signature, and uploads the APK, source archives, report and quality outputs. Artifact retention is seven days.

## Updates and signing

The current APK is debug-signed. Debug signing is suitable for initial testing but is not a persistent release identity across clean runners. Stable release updates require a persistent keystore that the owner creates and safely backs up, with signing values stored only in GitHub encrypted secrets. Never upload a keystore or password to the repository or chat.

## Important limitations

- The current app is single-workspace and local-first. Five-user isolation and cloud sync are not implemented.
- Job support includes manual entry, portal handoff, Android text sharing and optional permitted public RSS/Atom feeds. There is no universal job-board scraper or universal auto-apply integration.
- The optional AI endpoint is configured by the user and may have provider charges.
- Export important data before uninstalling or changing devices.
- GitHub Actions usage and artifact retention are subject to account plan limits. No billing changes or paid infrastructure are configured by this project.
