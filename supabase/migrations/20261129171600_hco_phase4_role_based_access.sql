-- Least-privilege roles: owner/admin manage sources; reviewer moderates; analyst reads.
drop policy if exists "Admins manage job sources" on public.hco_job_sources;
create policy "Admin team reads job sources" on public.hco_job_sources for select to authenticated using(exists(select 1 from public.hco_admin_members m where m.user_id=(select auth.uid()) and m.active));
create policy "Owners and admins insert job sources" on public.hco_job_sources for insert to authenticated with check(exists(select 1 from public.hco_admin_members m where m.user_id=(select auth.uid()) and m.active and m.role in ('owner','admin')));
create policy "Owners and admins update job sources" on public.hco_job_sources for update to authenticated using(exists(select 1 from public.hco_admin_members m where m.user_id=(select auth.uid()) and m.active and m.role in ('owner','admin'))) with check(exists(select 1 from public.hco_admin_members m where m.user_id=(select auth.uid()) and m.active and m.role in ('owner','admin')));
create policy "Owners and admins delete job sources" on public.hco_job_sources for delete to authenticated using(exists(select 1 from public.hco_admin_members m where m.user_id=(select auth.uid()) and m.active and m.role in ('owner','admin')));
drop policy if exists "Admins and candidates read permitted listings" on public.hco_global_listings;
create policy "Admin team and candidates read permitted listings" on public.hco_global_listings for select to authenticated using(exists(select 1 from public.hco_admin_members m where m.user_id=(select auth.uid()) and m.active) or (moderation_status='approved' and (expires_at is null or expires_at>now())));
drop policy if exists "Admins insert global listings" on public.hco_global_listings;
create policy "Review team inserts global listings" on public.hco_global_listings for insert to authenticated with check(exists(select 1 from public.hco_admin_members m where m.user_id=(select auth.uid()) and m.active and m.role in ('owner','admin','reviewer')));
drop policy if exists "Admins update global listings" on public.hco_global_listings;
create policy "Review team updates global listings" on public.hco_global_listings for update to authenticated using(exists(select 1 from public.hco_admin_members m where m.user_id=(select auth.uid()) and m.active and m.role in ('owner','admin','reviewer'))) with check(exists(select 1 from public.hco_admin_members m where m.user_id=(select auth.uid()) and m.active and m.role in ('owner','admin','reviewer')));
drop policy if exists "Admins delete global listings" on public.hco_global_listings;
create policy "Owners and admins delete global listings" on public.hco_global_listings for delete to authenticated using(exists(select 1 from public.hco_admin_members m where m.user_id=(select auth.uid()) and m.active and m.role in ('owner','admin')));
drop policy if exists "Admins manage source runs" on public.hco_source_runs;
create policy "Admin team reads source runs" on public.hco_source_runs for select to authenticated using(exists(select 1 from public.hco_admin_members m where m.user_id=(select auth.uid()) and m.active));
drop policy if exists "Admins manage moderation events" on public.hco_moderation_events;
create policy "Admin team reads moderation events" on public.hco_moderation_events for select to authenticated using(exists(select 1 from public.hco_admin_members m where m.user_id=(select auth.uid()) and m.active));
create policy "Review team records moderation events" on public.hco_moderation_events for insert to authenticated with check(actor_id=(select auth.uid()) and exists(select 1 from public.hco_admin_members m where m.user_id=(select auth.uid()) and m.active and m.role in ('owner','admin','reviewer')));
