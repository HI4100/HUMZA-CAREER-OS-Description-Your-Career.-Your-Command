-- HCO Phase 3 RLS performance hardening.
-- Re-evaluate auth.uid() once per statement instead of once per row.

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
