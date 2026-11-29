# Feature implementation and operating boundaries

| Area | Implemented in this Android build | External requirement / limit |
|---|---|---|
| Dashboard | Local KPI counts, quick actions, due follow-ups | Counts are only as complete as the records entered/imported |
| Opportunity discovery | Portal launchers, manual entry, Android Share-to-add, configurable public RSS/Atom imports | No universal portal crawler; no LinkedIn/Internshala account scraping |
| Matching | Local rule-based role/location estimate | Not an ATS score or probability of selection |
| Eligibility | AI review prompt and conservative unknown handling | User must verify education, year, work authorization and other requirements in the listing |
| Resume Studio | Two local resume tracks, editor, PDF export | User must verify content and formatting before submission |
| Cover letters | Optional configured AI generation | Requires the user's own compatible API endpoint, model and key |
| Application operator | Guided review, open original listing, status gate | No bypass of CAPTCHA, portal login, anti-bot measures or final-submit controls |
| Application CRM | Local statuses, notes, follow-up date, CSV export | Email sync and portal status scraping are not included |
| Employer intelligence | Payment-language warnings and external research handoff | No automated corporate registry/review verification service is included |
| Interview lab | Offline question bank and optional AI feedback | AI feedback requires configured API access |
| Skill inventory | Editable verified-skill checklist and progress | Does not claim skill proficiency from course attendance alone |
| Notifications | WorkManager follow-up and feed workers | Best-effort Android background scheduling; notification permission required |
| Security | Keystore-encrypted AI key, private local data, HTTPS-only AI endpoint | Device security and provider data policies still matter |
| Backup | CSV export | No automatic cloud backup or CSV restore flow in this version |

## Why there is no sign-in or server database

This is a single-user, on-device Android app. Adding remote authentication, Supabase or a hosted database would conflict with the Android-only/no-hosting requirement. The local database therefore does not implement server-side Row Level Security. App sandboxing and device storage permissions protect the local database.
