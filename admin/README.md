# HCO Admin Control Room

Separate operations console for HCO's shared job catalogue. It is intentionally not part of the candidate Android app.

## What it can manage
- Shared public job sources and their enable/disable state.
- Public listing moderation (approve, reject, duplicate, expire).
- Quality flags and quality score review.
- Source-run health and ingestion counts.
- Admin-triggered public-feed ingestion from Jobicy, Remotive and Remote OK through the deployed `hco-ingest-jobs` Edge Function. New listings enter `pending` moderation; existing admin decisions are preserved.
- Moderation audit events.

## What it cannot access
Candidate resumes and extracted resume text, private job applications, interview notes, account passwords, OAuth tokens and personal profile data are not part of the admin schema.

## Provision the first administrator
1. Create a normal HCO account in the Android app or Supabase Auth.
2. In Supabase Dashboard → Authentication → Users, copy that account's UUID.
3. In SQL Editor, run this statement, replacing the UUID and display name:

```sql
insert into public.hco_admin_members (user_id, display_name, role, active)
values ('YOUR-AUTH-USER-UUID', 'HCO Owner', 'owner', true);
```

4. Sign in at the admin console using that account's email and password.

The admin allow-list has no client-side insert/update/delete privileges. A signed-in candidate cannot self-promote. Remove access by setting `active=false` from the Supabase dashboard/SQL editor.

## Hosting
The console is static and can be hosted on any HTTPS static host. Publish the `admin/` folder as the site root. It uses only the HCO-MAIN project URL and public publishable key. Never add a Supabase service-role key to the static files, repository, or browser.

## Important deployment status
The schema is applied to HCO-MAIN, the `hco-ingest-jobs` Edge Function is deployed with JWT verification, and the console source is committed. The admin console's Run public feed sync button invokes the function; only allow-listed admins pass the server-side membership check. Hosting/domain configuration and the first owner allow-list entry are owner-controlled deployment steps. The console will deny access until the first admin account is provisioned.

## Current source connectors
The source registry contains public API feeds (Youth4work, Jobicy, Remotive, Remote OK), employer ATS board types (Greenhouse, Lever, Ashby), and candidate-side handoff entries (LinkedIn, Indeed, Naukri, Internshala, Foundit, Wellfound). The deployed ingestion worker currently polls Jobicy, Remotive and Remote OK. Registry entries are capability labels, not proof of OAuth approval or automatic submission permission. Candidate apply access remains provider-specific.
