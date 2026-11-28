-- RS Admin: gestão do catálogo (editar/apagar/adicionar produtos, números e importação)
drop policy if exists catalog_admin_insert on public.catalog;
drop policy if exists catalog_admin_update on public.catalog;
drop policy if exists catalog_admin_delete on public.catalog;
create policy catalog_admin_insert on public.catalog for insert to authenticated with check ((select public.is_admin()));
create policy catalog_admin_update on public.catalog for update to authenticated using ((select public.is_admin())) with check ((select public.is_admin()));
create policy catalog_admin_delete on public.catalog for delete to authenticated using ((select public.is_admin()));

create or replace function public.admin_catalog_stats() returns json
language plpgsql stable security definer set search_path = public as $$
declare r json;
begin
  if not public.is_admin() then raise exception 'not admin'; end if;
  select json_build_object(
    'total', (select count(*) from catalog),
    'today', (select count(*) from catalog where created_at > now() - interval '24 hours'),
    'users', (select count(*) from catalog where source = 'user'),
    'by_category', (select coalesce(json_agg(x order by x.n desc), '[]') from (select coalesce(nullif(category, ''), 'Sem categoria') as category, count(*) n from catalog group by 1) x),
    'by_source', (select coalesce(json_agg(x order by x.n desc), '[]') from (select source, count(*) n from catalog group by 1) x),
    'top', (select coalesce(json_agg(x), '[]') from (select barcode, name, hits from catalog where hits > 0 order by hits desc limit 10) x),
    'seed', (select json_build_object('total', count(*), 'done', count(*) filter (where done), 'pending', count(*) filter (where not done),
              'errors', count(*) filter (where last_error <> ''), 'last', max(updated_at)) from catalog_seed)
  ) into r;
  return r;
end; $$;
revoke execute on function public.admin_catalog_stats() from public, anon;
grant execute on function public.admin_catalog_stats() to authenticated;

-- Retoma a importação em segundo plano (a chave secreta nunca sai do banco)
create or replace function public.admin_catalog_resume() returns boolean
language plpgsql security definer set search_path = public, extensions as $$
begin
  if not public.is_admin() then raise exception 'not admin'; end if;
  update catalog_seed set params = params - 'err', last_error = '' where not done;
  perform net.http_post(
    url := 'https://yycbznbocdylbghutdrp.supabase.co/functions/v1/catalog-seed',
    headers := jsonb_build_object('Content-Type', 'application/json', 'x-seed-key', (select value from app_secrets where name = 'seed_key')),
    body := '{}'::jsonb, timeout_milliseconds := 150000);
  return true;
end; $$;
revoke execute on function public.admin_catalog_resume() from public, anon;
grant execute on function public.admin_catalog_resume() to authenticated;
