# HCO Platform Capability Matrix

This matrix separates discovery, account connection, and direct application submission. A platform appearing in HCO does not imply it has granted candidate-side API access.

| Platform / source | Discovery in HCO | Candidate account connection | Direct submit by HCO | Current behaviour |
|---|---|---|---|---|
| Youth4work | Public jobs API | OAuth 2.1 + PKCE | Yes, provider API | One job per explicit approval; provider confirmation required; provider daily cap applies |
| Jobicy | Public feed | Not required | No | Import listing and open official apply page |
| Remotive | Public feed | Not required | No | Import listing and open official apply page |
| Remote OK | Public feed | Not required | No | Import listing and open official apply page |
| Greenhouse boards | Public employer boards configured by user | No universal candidate OAuth | No | Discover board jobs; open employer application page; Autofill where compatible |
| Lever boards | Public employer boards configured by user | No universal candidate OAuth | No | Discover board jobs; open employer application page; Autofill where compatible |
| Ashby boards | Public employer boards configured by user | No universal candidate OAuth | No | Discover board jobs; open employer application page; Autofill where compatible |
| LinkedIn | Official handoff / user-provided listing | Candidate account remains on LinkedIn | Not available | Open official listing; user completes application |
| Indeed India | Official handoff / supported public links | Candidate account remains on Indeed | Not available | Open official listing; user completes application |
| Naukri | Official handoff / supported public links | Candidate account remains on Naukri | Not available | Open official listing; user completes application |
| Internshala | Official handoff / supported public links | Candidate account remains on Internshala | Not available | Open official listing; user completes application |
| Foundit | Official handoff / supported public links | Candidate account remains on Foundit | Not available | Open official listing; user completes application |
| Wellfound | Official handoff / supported public links | Candidate account remains on Wellfound | Not available | Open official listing; user completes application |
| Arbitrary employer websites | User-added public career board / RSS when supported | Depends on employer | Not available by default | Open official application page; no credential scraping or CAPTCHA bypass |

## Rules
- Candidate login credentials are never collected by HCO for third-party job portals.
- Employer-side Greenhouse/Lever/Ashby application APIs require employer credentials/permissions, not an ordinary candidate account.
- A direct application is marked Submitted only after the provider returns a confirmed success.
- No CAPTCHA solving, hidden session reuse, login bypass, rate-limit evasion or uncontrolled bulk apply.
- Additional direct-submit adapters can be added only after the provider documents and authorizes candidate-side access and the adapter passes security and real-account tests.
