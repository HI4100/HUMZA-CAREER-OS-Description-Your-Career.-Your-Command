# HUMZA CAREER OS — HCO 3.0 Security & Multi-user Edition

**Your Career. Your Command.**  
**Made by Humza Warsi (Kryptic Slade) ✨✨**

HCO is a native Android career workspace with an offline-first local tracker, resume-first onboarding and guided job-application preparation.

## Current release lane

- Branch: release/3.0-security-multiuser
- Android version target: 3.0.0 (versionCode 5)
- Application ID: com.krypticslade.humzacareer
- Minimum Android: API 26 / Android 8.0
- Compile / target SDK: 35
- JDK: 17
- Gradle: 8.13
- UI: Kotlin + Jetpack Compose

Phase 3 CI has passed (35 unit tests, Lint and APK signature/artifact verification). Physical-device smoke testing, live account verification and production signing remain before public release.

## Main capabilities in this source branch

- Light, Dark and System appearance modes, with white and emerald as the default.
- Animated welcome flow, dashboard and six primary navigation areas.
- Resume-first onboarding: import PDF, DOCX or TXT; scan locally; review extracted details; or use guided resume creation.
- Two editable resume tracks, standard PDF export and job-specific AI-tailored resume drafts with editable PDF export.
- Multi-source job discovery from Youth4work, Jobicy, Remotive and Remote OK, plus saved Greenhouse / Lever / Ashby boards, public RSS, Android share imports and manual entry.
- Multi-page Youth4work job search, source attribution, original apply links, profile matching, deduplication and periodic feed refresh.
- Supabase email/password accounts, per-workspace encrypted sessions and optional cloud sync for application and interview records.
- Youth4work OAuth 2.1 account connection, explicit-approval single-job apply and provider application-history sync.
- Transparent job-match estimates, keyword coverage and conservative risk-language warnings.
- INR monthly stipend normalization when currency and period are explicit.
- Company and listing source indicators with unverified warnings.
- Local application CRM, pipeline stages, notes, follow-ups and evidence-gated submission confirmation.
- AI-assisted tailored cover letters and common application answer packs, using the user's configured endpoint.
- Dedicated interview tracker with application linking, meeting links, interviewer details, notes, outcomes and reminders, plus offline interview preparation and skills checklist.
- Career analytics and local application-email classification with approval before CRM updates.
- Daily follow-up and near-term deadline reminders.
- Android Autofill suggestions for compatible standard name, email and phone fields.
- Local CSV export and isolated local workspaces.

See FEATURE-STATUS-MASTER.txt for the implemented, limited and not-yet-implemented inventory.

## Phase 3 backend setup

1. Dedicated Supabase project: `HCO-MAIN` (`ap-south-1`). The Phase 3 schema and RLS policies have been applied and verified.
2. The Android build defaults to HCO-MAIN's project URL and public publishable key. Override with `HCO_SUPABASE_URL` and `HCO_SUPABASE_PUBLISHABLE_KEY` in ignored `local.properties` or the build environment when using another project. A publishable key is client-safe; never embed a secret/service-role key.
3. Build HCO 3.0. In Settings, create an account, verify the email if confirmation is enabled, then sign in.
4. Sync the active local workspace. Test on a second device with the same account, then use a second test account to verify row isolation.
5. In Settings, connect Youth4work through its official OAuth consent page. Review a listing and approve only the individual application you are ready to send.

Cloud sync includes job/application records and interview records. Original resume files and extracted resume text stay on the phone. The owner must still create a real account, complete email verification if enabled, and perform two-account isolation and two-device sync acceptance before relying on cloud sync.

## Application assistant boundary

The queue prepares a job-specific cover letter and answer pack, saves the reviewed material, offers Android Autofill where supported and opens the employer's official application page. Youth4work is the one direct-submit integration in this Phase 3 branch: after OAuth consent, HCO can apply to one selected job only after a separate user confirmation. HCO records Submitted only if Youth4work confirms that it applied. HCO can also sync the provider's application history into the CRM.

This is not bulk auto-apply or universal portal automation. Youth4work documents a maximum of 25 applications per rolling 24 hours. LinkedIn, Internshala, Indeed, Naukri and other portals remain user-led official-page handoffs. HCO does not bypass CAPTCHA, anti-bot checks or login restrictions.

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
- Each workspace can connect its own Supabase account. Refresh tokens are encrypted using a workspace-specific Android Keystore AES-GCM key.
- Supabase RLS policies isolate each account's application and interview rows. The owner must apply the migration and pass two-account/two-device tests before relying on production data.
- Cloud sync covers CRM and interview records only. Resume files and extracted resume text stay local.
- A local workspace PIN is an on-device lock, separate from the signed-in cloud identity.
- Export important data before uninstalling or changing devices.

## Phone-first build

The parent repository owns the GitHub Actions Android APK workflow. From GitHub Mobile or a browser:

1. Open the private repository's Actions tab.
2. Select HUMZA CAREER OS - Android APK.
3. Run the workflow on release/3.0-security-multiuser, or push a branch change to trigger it.
4. Wait for a completed successful run.
5. Download the workflow artifact and inspect the APK, source archive, build report, test results and Lint report.

Do not distribute a debug-signed APK as the public release. Production signing requires a release keystore controlled and backed up by the owner. Never share the keystore password in chat or commit the key to Git.

## Verification

The Phase 3 branch's tests, Lint and APK build must be checked in its latest Actions run. Physical installation and smoke testing on an Android phone remain required. The source repository's earlier successful build is not proof that the latest HCO 2.0 changes compile.
