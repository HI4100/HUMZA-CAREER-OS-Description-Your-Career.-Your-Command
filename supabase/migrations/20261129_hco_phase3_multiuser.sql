-- HCO Phase 3: per-user cloud records.
-- Run in the Supabase SQL Editor for the owner-controlled HCO project.
-- Android uses only the public anon key. Never ship a service-role key.

create table if not exists public.career_opportunities (
    user_id uuid not null references auth.users(id) on delete cascade,
    client_id text not null,
    company text not null,
    role text not null,
    location text not null default 'Not specified',
    stipend text not null default 'Not disclosed',
    duration text not null default 'Not specified',
    source text not null default 'Manual',
    url text not null default '',
    description text not null default '',
    deadline text not null default '',
    status text not null default 'Discovered',
    match_score integer not null default 0 check (match_score between 0 and 100),
    risk_level text not null default 'Not checked',
    risk_notes text not null default '',
    resume_profile text not null default 'Not selected',
    cover_letter text not null default '',
    notes text not null default '',
    next_follow_up text not null default '',
    confirmation text not null default '',
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now(),
    deleted_at timestamptz,
    primary key (user_id, client_id)
);

create index if not exists idx_career_opportunities_user_updated
    on public.career_opportunities (user_id, updated_at desc);
create index if not exists idx_career_opportunities_user_status
    on public.career_opportunities (user_id, status);

create table if not exists public.career_interviews (
    user_id uuid not null references auth.users(id) on delete cascade,
    client_id text not null,
    opportunity_client_id text not null default '',
    company text not null,
    role text not null,
    scheduled_at timestamptz not null,
    duration_minutes integer not null default 45 check (duration_minutes between 5 and 240),
    mode text not null default 'Online',
    meeting_link text not null default '',
    interviewer text not null default '',
    notes text not null default '',
    status text not null default 'Scheduled',
    outcome text not null default '',
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now(),
    deleted_at timestamptz,
    primary key (user_id, client_id)
);

create index if not exists idx_career_interviews_user_scheduled
    on public.career_interviews (user_id, scheduled_at);
create index if not exists idx_career_interviews_user_updated
    on public.career_interviews (user_id, updated_at desc);

alter table public.career_opportunities enable row level security;
alter table public.career_interviews enable row level security;

-- Remove default anonymous table grants; signed-out clients have no career-data access.
revoke all on table public.career_opportunities from anon;
revoke all on table public.career_interviews from anon;

drop policy if exists "Users manage their own career opportunities" on public.career_opportunities;
create policy "Users manage their own career opportunities"
    on public.career_opportunities
    for all to authenticated
    using ((select auth.uid()) = user_id)
    with check ((select auth.uid()) = user_id);

drop policy if exists "Users manage their own career interviews" on public.career_interviews;
create policy "Users manage their own career interviews"
    on public.career_interviews
    for all to authenticated
    using ((select auth.uid()) = user_id)
    with check ((select auth.uid()) = user_id);

grant select, insert, update, delete on public.career_opportunities to authenticated;
grant select, insert, update, delete on public.career_interviews to authenticated;
