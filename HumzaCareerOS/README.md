# HUMZA CAREER OS — HCO 2.0 Launch Edition

**Your Career. Your Command.**  
**Made by Humza Warsi (Kryptic Slade) ✨✨**

HCO is a native Android career workspace with an offline-first local tracker, resume-first onboarding and guided job-application preparation.

## Current release lane

- Branch: release/2.0-launch-edition
- Android version target: 2.0.0 (versionCode 4)
- Application ID: com.krypticslade.humzacareer
- Minimum Android: API 26 / Android 8.0
- Compile / target SDK: 35
- JDK: 17
- Gradle: 8.13
- UI: Kotlin + Jetpack Compose

This is an active release-development branch. A green CI build and physical-device smoke test are still required before calling the app release-ready.

## Main capabilities in this source branch

- Light, Dark and System appearance modes, with white and emerald as the default.
- Animated welcome flow, dashboard and five primary navigation areas.
- Resume-first onboarding: import PDF, DOCX or TXT; scan locally; review extracted details; or use guided resume creation.
- Two editable resume tracks, standard PDF export and job-specific AI-tailored resume drafts with editable PDF export.
- Job discovery from public Greenhouse, Lever and Ashby boards, configured public RSS feeds, Android share imports, manual entry and portal handoff.
- Transparent job-match estimates, keyword coverage and conservative risk-language warnings.
- INR monthly stipend normalization when currency and period are explicit.
- Company and listing source indicators with unverified warnings.
- Local application CRM, pipeline stages, notes, follow-ups and evidence-gated submission confirmation.
- AI-assisted tailored cover letters and common application answer packs, using the user's configured endpoint.
- Offline interview preparation and skills checklist.
- Career analytics and local application-email classification with approval before CRM updates.
- Daily follow-up and near-term deadline reminders.
- Android Autofill suggestions for compatible standard name, email and phone fields.
- Local CSV export and isolated local workspaces.

See FEATURE-STATUS-MASTER.txt for the implemented, limited and not-yet-implemented inventory.

## Application assistant boundary

The application queue prepares a job-specific cover letter and answer pack, saves the reviewed material, offers Android Autofill where supported, and opens the employer's official application page.

It does not sign in to job portals, bypass CAPTCHA or anti-bot protection, or universally submit applications. Selecting LinkedIn, Internshala, Indeed, Naukri or another portal in preferences does not connect an account. A future direct submission must use a supported, authorized integration and must require user approval. HCO marks an application submitted only after the user confirms the real submission and supplies evidence.

## Resume and AI privacy

- PDF, DOCX and TXT import is processed locally in the application.
- The imported resume copy is saved in private app storage.
- AI is optional. A user-configured HTTPS endpoint and key are required for AI-generated cover letters, application answers and coaching.
- The API key is encrypted using Android Keystore.
- Resume or job context is sent to the chosen provider only when the user invokes an AI action.
- The AI provider may charge for requests. No AI key is bundled.

## Data and workspaces

- Opportunity/application data and profile settings are stored locally.
- The app supports separate local workspaces with workspace-specific databases, preferences and encrypted key namespaces.
- Workspace PIN protection is local to this installation; it is not a cloud account or server-side identity system.
- Cloud synchronization, server-side accounts and account recovery are not included.
- Export important data before uninstalling or changing devices.

## Phone-first build

The parent repository owns the GitHub Actions Android APK workflow. From GitHub Mobile or a browser:

1. Open the private repository's Actions tab.
2. Select HUMZA CAREER OS - Android APK.
3. Run the workflow on release/2.0-launch-edition, or push a branch change to trigger it.
4. Wait for a completed successful run.
5. Download the workflow artifact and inspect the APK, source archive, build report, test results and Lint report.

Do not distribute a debug-signed APK as the public release. Production signing requires a release keystore controlled and backed up by the owner. Never share the keystore password in chat or commit the key to Git.

## Verification

The current branch's tests, Lint and APK build must be checked in its latest Actions run. Physical installation and smoke testing on an Android phone remain required. The source repository's earlier successful build is not proof that the latest HCO 2.0 changes compile.
