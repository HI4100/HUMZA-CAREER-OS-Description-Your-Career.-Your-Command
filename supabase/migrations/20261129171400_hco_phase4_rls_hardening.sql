-- Remove SECURITY DEFINER helpers and use self-scoped admin membership in RLS.
drop policy if exists "Admins read admin membership" on public.hco_admin_members;
create policy "Users read only their own admin membership" on public.hco_admin_members for select to authenticated using(user_id=(select auth.uid()) and active=true);
drop policy if exists "Admins manage job sources" on public.hco_job_sources;
create policy "Admins manage job sources" on public.hco_job_sources for all to authenticated
using(exists(select 1 from public.hco_admin_members m where m.user_id=(select auth.uid()) and m.active))
with check(exists(select 1 from public.hco_admin_members m where m.user_id=(select auth.uid()) and m.active));
drop policy if exists "Admins manage global listings" on public.hco_global_listings;
drop policy if exists "Candidates read approved public listings" on public.hco_global_listings;
create policy "Admins and candidates read permitted listings" on public.hco_global_listings for select to authenticated
using(exists(select 1 from public.hco_admin_members m where m.user_id=(select auth.uid()) and m.active) or (moderation_status='approved' and (expires_at is null or expires_at>now())));
create policy "Admins insert global listings" on public.hco_global_listings for insert to authenticated
with check(exists(select 1 from public.hco_admin_members m where m.user_id=(select auth.uid()) and m.active));
create policy "Admins update global listings" on public.hco_global_listings for update to authenticated
using(exists(select 1 from public.hco_admin_members m where m.user_id=(select auth.uid()) and m.active))
with check(exists(select 1 from public.hco_admin_members m where m.user_id=(select auth.uid()) and m.active));
create policy "Admins delete global listings" on public.hco_global_listings for delete to authenticated
using(exists(select 1 from public.hco_admin_members m where m.user_id=(select auth.uid()) and m.active));
drop policy if exists "Admins manage source runs" on public.hco_source_runs;
create policy "Admins manage source runs" on public.hco_source_runs for all to authenticated
using(exists(select 1 from public.hco_admin_members m where m.user_id=(select auth.uid()) and m.active))
with check(exists(select 1 from public.hco_admin_members m where m.user_id=(select auth.uid()) and m.active));
drop policy if exists "Admins manage moderation events" on public.hco_moderation_events;
create policy "Admins manage moderation events" on public.hco_moderation_events for all to authenticated
using(exists(select 1 from public.hco_admin_members m where m.user_id=(select auth.uid()) and m.active))
with check(exists(select 1 from public.hco_admin_members m where m.user_id=(select auth.uid()) and m.active));
drop function if exists public.hco_admin_role();
drop function if exists public.hco_is_admin();
create index if not exists idx_hco_global_listings_duplicate_of on public.hco_global_listings(duplicate_of);
create index if not exists idx_hco_global_listings_reviewed_by on public.hco_global_listings(reviewed_by);
create index if not exists idx_hco_moderation_events_actor_id on public.hco_moderation_events(actor_id);
create index if not exists idx_hco_moderation_events_listing_id on public.hco_moderation_events(listing_id);
create index if not exists idx_hco_source_runs_source_id on public.hco_source_runs(source_id);
