-- Explicitly remove inherited/default privileges from the admin allow-list.
revoke all on public.hco_admin_members from public, anon, authenticated;
grant select on public.hco_admin_members to authenticated;
