# HUMZA CAREER OS — automated and device QA checklist

## Automated regression tests

The `testDebugUnitTest` task includes JUnit coverage for:
- Match-score range and relevant-vs-unrelated opportunities.
- Payment-related warning language and the explicit "Not verified" fallback.
- Application status catalog uniqueness and submitted-stage classification.
- Conservative defaults for new opportunity records.

Every cloud build also runs Android Lint and assembles the debug APK. The workflow verifies the APK signature and uploads reports with the artifact.

## Manual Android device checks

- [ ] Install the debug APK on an Android 8.0+ device.
- [ ] App opens without a crash.
- [ ] Dashboard renders and bottom navigation switches between screens.
- [ ] Add a test opportunity; close and reopen the app; confirm it persists.
- [ ] Search the opportunity by company and role.
- [ ] Share a job URL from a browser to HUMZA CAREER OS; verify that the add form pre-fills the shared link/text.
- [ ] Edit an RSS-imported record so the placeholder employer can be replaced with the verified company name.
- [ ] Move it to Shortlisted and Preparing.
- [ ] Open the original listing in the external browser.
- [ ] Confirm that Submitted cannot be selected without the submission confirmation acknowledgement.
- [ ] Add a follow-up date and verify that the follow-up worker is scheduled.
- [ ] Save and export both resume profiles as PDFs.
- [ ] Confirm that blank resume fields do not appear as invented credentials.
- [ ] Mark only demonstrable skills in Skills Studio.
- [ ] Confirm offline interview questions render without AI configuration.
- [ ] Configure an approved HTTPS AI endpoint and test one request.
- [ ] Reopen Settings and confirm the API key is not displayed in plaintext.
- [ ] Add a permitted test RSS feed and run Sync now.
- [ ] Export tracker records to CSV and open the CSV in a spreadsheet app.
- [ ] Test notification permission granted and denied states.
- [ ] Verify no portal credentials are requested or stored by the app.
