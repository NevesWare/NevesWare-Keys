-- RS Stock Z (com.flowlabs.rsstockz): atualizações só deste pacote
drop function if exists public.check_update(text, integer);
create or replace function public.check_update(p_sha text, p_version_code integer, p_package text default 'com.flowlabs.rsstockz')
returns json language sql stable set search_path to 'public' as $$
  with latest as (
    select * from public.app_releases
    where published and (package_name is null or package_name = coalesce(p_package, 'com.flowlabs.rsstockz'))
    order by version_code desc limit 1
  )
  select json_build_object(
    'up_to_date', coalesce((select case
        when l.sha256 is not null and p_sha is not null then l.sha256 = p_sha
        else coalesce(l.apk_version_code, l.version_code) <= coalesce(p_version_code, 0) end from latest l), true),
    'installable', coalesce((select coalesce(l.apk_version_code, 0) >= coalesce(p_version_code, 0) or l.apk_version_code is null from latest l), true),
    'release', (select row_to_json(l) from latest l)
  );
$$;
grant execute on function public.check_update(text, integer, text) to anon, authenticated;

create or replace function public.admin_update_stats() returns json
language plpgsql stable security definer set search_path to 'public' as $$
declare l public.app_releases; up int; outd int; unk int;
begin
  if not public.is_admin() then raise exception 'not admin'; end if;
  select * into l from public.app_releases where published and (package_name is null or package_name = 'com.flowlabs.rsstockz') order by version_code desc limit 1;
  select count(*) filter (where ok), count(*) filter (where not ok), count(*) filter (where ok is null) into up, outd, unk from (
    select case when l.id is null or p.app_version_code is null then null
                when l.sha256 is not null and p.app_sha256 is not null then l.sha256 = p.app_sha256
                else coalesce(l.apk_version_code, l.version_code) <= p.app_version_code end as ok
    from public.profiles p) t;
  return json_build_object('up_to_date', up, 'outdated', outd, 'unknown', unk);
end; $$;

delete from public.app_releases where package_name = 'com.flowlabs.rsstockw';
