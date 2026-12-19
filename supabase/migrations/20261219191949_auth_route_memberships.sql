-- Las membresías se aprovisionan mediante acceso administrativo.
create table public.membresias_auth (
    user_id uuid not null references auth.users(id) on delete cascade,
    dni text not null check (char_length(btrim(dni)) between 1 and 32 and dni = btrim(dni)),
    caja text not null check (char_length(btrim(caja)) between 1 and 128 and caja = btrim(caja)),
    activo boolean not null default true,
    primary key (user_id, caja, dni)
);
alter table public.membresias_auth enable row level security;
revoke all on public.membresias_auth from anon, authenticated;
grant select on public.membresias_auth to authenticated;
grant all on public.membresias_auth to service_role;
create policy "Leer membresías propias activas" on public.membresias_auth
    for select to authenticated using ((select auth.uid()) = user_id and activo);
