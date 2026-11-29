-- HCO Phase 4: separate admin and shared job-quality control plane.
-- Candidate resumes, extracted resume text, private applications and interviews are excluded.
create table if not exists public.hco_admin_members (
 user_id uuid primary key references auth.users(id) on delete cascade,
 display_name text not null default '',
 role text not null default 'reviewer' check(role in ('owner','admin','reviewer','analyst')),
 active boolean not null default true, created_at timestamptz not null default now()
);
create table if not exists public.hco_job_sources (
 id uuid primary key default gen_random_uuid(), source_key text not null unique,
 display_name text not null, source_type text not null check(source_type in ('public_api','rss','ats_board','partner_oauth','manual')),
 base_url text not null default '', enabled boolean not null default true,
 trust_level text not null default 'unverified' check(trust_level in ('unverified','community','verified','official')),
 refresh_interval_minutes integer not null default 360 check(refresh_interval_minutes between 15 and 10080),
 last_checked_at timestamptz, last_success_at timestamptz, last_error text not null default '',
 created_at timestamptz not null default now(), updated_at timestamptz not null default now()
);
create table if not exists public.hco_global_listings (
 id uuid primary key default gen_random_uuid(), source_id uuid references public.hco_job_sources(id) on delete set null,
 external_id text not null default '', company text not null, role text not null,
 location text not null default 'Not specified', work_type text not null default 'unspecified',
 employment_type text not null default 'unspecified', salary_text text not null default '',
 apply_url text not null, description text not null default '', posted_at timestamptz, expires_at timestamptz,
 first_seen_at timestamptz not null default now(), last_seen_at timestamptz not null default now(),
 content_hash text not null default '', quality_score integer not null default 0 check(quality_score between 0 and 100),
 quality_flags text[] not null default '{}',
 moderation_status text not null default 'pending' check(moderation_status in ('pending','approved','rejected','expired','duplicate')),
 duplicate_of uuid references public.hco_global_listings(id) on delete set null,
 reviewed_by uuid references auth.users(id) on delete set null, reviewed_at timestamptz,
 created_at timestamptz not null default now(), updated_at timestamptz not null default now(),
 unique(source_id,external_id)
);
create table if not exists public.hco_source_runs (
 id uuid primary key default gen_random_uuid(), source_id uuid references public.hco_job_sources(id) on delete set null,
 started_at timestamptz not null default now(), finished_at timestamptz,
 status text not null default 'running' check(status in ('running','success','partial','failed')),
 fetched_count integer not null default 0, inserted_count integer not null default 0,
 updated_count integer not null default 0, rejected_count integer not null default 0, error_summary text not null default ''
);
create table if not exists public.hco_moderation_events (
 id uuid primary key default gen_random_uuid(), listing_id uuid references public.hco_global_listings(id) on delete set null,
 actor_id uuid references auth.users(id) on delete set null,
 action text not null check(action in ('approve','reject','mark_duplicate','expire','reopen','edit')),
 reason text not null default '', created_at timestamptz not null default now()
);
create index if not exists idx_hco_global_listings_status_seen on public.hco_global_listings(moderation_status,last_seen_at desc);
create index if not exists idx_hco_global_listings_company_role on public.hco_global_listings(lower(company),lower(role));
create index if not exists idx_hco_global_listings_quality on public.hco_global_listings(quality_score desc,posted_at desc);
create index if not exists idx_hco_global_listings_duplicate_of on public.hco_global_listings(duplicate_of);
create index if not exists idx_hco_global_listings_reviewed_by on public.hco_global_listings(reviewed_by);
create index if not exists idx_hco_moderation_events_actor_id on public.hco_moderation_events(actor_id);
create index if not exists idx_hco_moderation_events_listing_id on public.hco_moderation_events(listing_id);
create index if not exists idx_hco_source_runs_source_id on public.hco_source_runs(source_id);
alter table public.hco_admin_members enable row level security;
alter table public.hco_job_sources enable row level security;
alter table public.hco_global_listings enable row level security;
alter table public.hco_source_runs enable row level security;
alter table public.hco_moderation_events enable row level security;
revoke all on public.hco_admin_members,public.hco_job_sources,public.hco_global_listings,public.hco_source_runs,public.hco_moderation_events from public,anon,authenticated;
grant select on public.hco_admin_members to authenticated;
grant select,insert,update,delete on public.hco_job_sources,public.hco_global_listings,public.hco_source_runs,public.hco_moderation_events to authenticated;
create policy "Users read only their own admin membership" on public.hco_admin_members for select to authenticated using(user_id=(select auth.uid()) and active=true);
create policy "Admins manage job sources" on public.hco_job_sources for all to authenticated using(exists(select 1 from public.hco_admin_members m where m.user_id=(select auth.uid()) and m.active=true)) with check(exists(select 1 from public.hco_admin_members m where m.user_id=(select auth.uid()) and m.active=true));
create policy "Admins and candidates read permitted listings" on public.hco_global_listings for select to authenticated using(exists(select 1 from public.hco_admin_members m where m.user_id=(select auth.uid()) and m.active=true) or (moderation_status='approved' and (expires_at is null or expires_at>now())));
create policy "Admins insert global listings" on public.hco_global_listings for insert to authenticated with check(exists(select 1 from public.hco_admin_members m where m.user_id=(select auth.uid()) and m.active=true));
create policy "Admins update global listings" on public.hco_global_listings for update to authenticated using(exists(select 1 from public.hco_admin_members m where m.user_id=(select auth.uid()) and m.active=true)) with check(exists(select 1 from public.hco_admin_members m where m.user_id=(select auth.uid()) and m.active=true));
create policy "Admins delete global listings" on public.hco_global_listings for delete to authenticated using(exists(select 1 from public.hco_admin_members m where m.user_id=(select auth.uid()) and m.active=true));
create policy "Admins manage source runs" on public.hco_source_runs for all to authenticated using(exists(select 1 from public.hco_admin_members m where m.user_id=(select auth.uid()) and m.active=true)) with check(exists(select 1 from public.hco_admin_members m where m.user_id=(select auth.uid()) and m.active=true));
create policy "Admins manage moderation events" on public.hco_moderation_events for all to authenticated using(exists(select 1 from public.hco_admin_members m where m.user_id=(select auth.uid()) and m.active=true)) with check(exists(select 1 from public.hco_admin_members m where m.user_id=(select auth.uid()) and m.active=true));
insert into public.hco_job_sources(source_key,display_name,source_type,base_url,trust_level,refresh_interval_minutes) values
('youth4work','Youth4work public jobs','public_api','https://www.youth4work.com/','official',60),
('jobicy','Jobicy public jobs','public_api','https://jobicy.com/','official',360),
('remotive','Remotive public jobs','public_api','https://remotive.com/','official',360),
('remoteok','Remote OK public jobs','public_api','https://remoteok.com/','official',360),
('greenhouse','Greenhouse employer boards','ats_board','https://www.greenhouse.io/','official',360),
('lever','Lever employer boards','ats_board','https://www.lever.co/','official',360),
('ashby','Ashby employer boards','ats_board','https://www.ashbyhq.com/','official',360),
('linkedin','LinkedIn candidate handoff','partner_oauth','https://www.linkedin.com/jobs/','unverified',1440),
('indeed','Indeed candidate handoff','partner_oauth','https://in.indeed.com/','unverified',1440),
('naukri','Naukri candidate handoff','partner_oauth','https://www.naukri.com/','unverified',1440),
('internshala','Internshala candidate handoff','partner_oauth','https://internshala.com/','unverified',1440),
('foundit','Foundit candidate handoff','partner_oauth','https://www.foundit.in/','unverified',1440),
('wellfound','Wellfound candidate handoff','partner_oauth','https://wellfound.com/','unverified',1440)
on conflict(source_key) do nothing;
comment on table public.hco_global_listings is 'Shared moderated job catalogue. Never store candidate resumes, private application notes or account credentials.';
comment on table public.hco_admin_members is 'Admin allow-list. Provision members manually using Supabase SQL; users cannot self-promote.';
