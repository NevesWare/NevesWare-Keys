-- =====================================================================
-- Flowlabs Hub — esquema do Supabase (cliente + admin no mesmo projeto)
-- Rode no SQL Editor do Supabase quando for conectar os apps.
-- Segurança: tudo protegido por RLS. Saldo, cargo e banimento só mudam
-- por funções do servidor ou pela equipe — o app nunca decide sozinho.
-- =====================================================================

-- ---------- perfis (1:1 com auth.users) ----------
create table if not exists public.profiles (
  id          uuid primary key references auth.users(id) on delete cascade,
  nick        text not null unique check (char_length(nick) between 3 and 24),
  email       text,
  role        text not null default 'user' check (role in ('user','vip','staff','admin')),
  balance     bigint not null default 0 check (balance >= 0),
  avatar_url  text default '',
  bio         text default '',
  banned      boolean not null default false,
  vip_until   timestamptz,               -- VIP temporário (null = sem prazo)
  last_daily  timestamptz,               -- última recompensa diária
  created_at  timestamptz not null default now()
);

create or replace function public.is_staff() returns boolean
language sql stable security definer set search_path = public as $$
  select exists (select 1 from profiles where id = auth.uid() and role in ('staff','admin') and not banned);
$$;

create or replace function public.is_admin() returns boolean
language sql stable security definer set search_path = public as $$
  select exists (select 1 from profiles where id = auth.uid() and role = 'admin' and not banned);
$$;

-- ---------- configuração global (linha única) ----------
create table if not exists public.app_config (
  id                  int primary key default 1 check (id = 1),
  maintenance         boolean not null default false,
  maintenance_msg     text not null default 'Estamos fazendo melhorias. Voltamos em breve!',
  latest_version_code int not null default 1,
  latest_version_name text not null default '1.0',
  apk_url             text not null default '',
  changelog           text not null default '',
  force_update        boolean not null default false,
  site_url            text not null default '',
  discord_url         text not null default '',
  support_online      boolean not null default true,
  chat_enabled        boolean not null default true,
  register_enabled    boolean not null default false,
  start_coins         bigint not null default 500,
  daily_reward        bigint not null default 50
);
insert into public.app_config (id) values (1) on conflict do nothing;

-- ---------- loja ----------
create table if not exists public.items (
  id            uuid primary key default gen_random_uuid(),
  type          text not null check (type in ('script','jogo','apk','arquivo','projeto','site')),
  name          text not null,
  game          text not null default '',
  short_desc    text not null default '',
  description   text not null default '',
  version       text not null default '1.0',
  price         bigint not null default 0 check (price >= 0),
  old_price     bigint not null default 0 check (old_price >= 0),  -- preço "de" (promoção)
  badge         text not null default '',                          -- selo: NOVO, PROMO…
  download_url  text not null default '',
  active        boolean not null default true,
  featured      boolean not null default false,
  sales         int not null default 0,
  created_at    timestamptz not null default now(),
  updated_at    timestamptz not null default now()
);

-- conteúdo pago separado: só quem comprou (ou a equipe) consegue ler
create table if not exists public.item_content (
  item_id  uuid primary key references public.items(id) on delete cascade,
  content  text not null default ''
);

create table if not exists public.purchases (
  user_id    uuid references public.profiles(id) on delete cascade,
  item_id    uuid references public.items(id) on delete cascade,
  price_paid bigint not null,
  created_at timestamptz not null default now(),
  primary key (user_id, item_id)
);

create table if not exists public.transactions (
  id         uuid primary key default gen_random_uuid(),
  user_id    uuid not null references public.profiles(id) on delete cascade,
  delta      bigint not null,
  reason     text not null,
  created_by uuid references public.profiles(id),
  created_at timestamptz not null default now()
);

-- ---------- avisos ----------
create table if not exists public.notices (
  id         uuid primary key default gen_random_uuid(),
  title      text not null,
  body       text not null default '',
  kind       text not null default 'info' check (kind in ('info','aviso','promo')),
  pinned     boolean not null default false,
  created_at timestamptz not null default now()
);

-- ---------- suporte ----------
create table if not exists public.tickets (
  id         uuid primary key default gen_random_uuid(),
  user_id    uuid not null references public.profiles(id) on delete cascade,
  subject    text not null,
  status     text not null default 'aberto' check (status in ('aberto','respondido','fechado')),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table if not exists public.ticket_messages (
  id         uuid primary key default gen_random_uuid(),
  ticket_id  uuid not null references public.tickets(id) on delete cascade,
  author_id  uuid not null references public.profiles(id),
  text       text not null check (char_length(text) between 1 and 4000),
  staff      boolean not null default false,
  created_at timestamptz not null default now()
);

-- ---------- chat global ----------
create table if not exists public.chat_messages (
  id         uuid primary key default gen_random_uuid(),
  user_id    uuid not null references public.profiles(id) on delete cascade,
  nick       text not null,
  role       text not null,
  text       text not null check (char_length(text) between 1 and 500),
  created_at timestamptz not null default now()
);

-- ---------- códigos de resgate (keys) ----------
create table if not exists public.codes (
  code       text primary key check (code = upper(code) and char_length(code) >= 4),
  coins      bigint not null default 0 check (coins >= 0),
  vip_days   int not null default 0 check (vip_days >= 0),
  max_uses   int not null default 1 check (max_uses >= 0),   -- 0 = ilimitado
  uses       int not null default 0,
  expires_at timestamptz,
  active     boolean not null default true,
  note       text not null default '',
  created_at timestamptz not null default now(),
  check (coins > 0 or vip_days > 0)
);

create table if not exists public.code_redemptions (
  code       text references public.codes(code) on delete cascade,
  user_id    uuid references public.profiles(id) on delete cascade,
  created_at timestamptz not null default now(),
  primary key (code, user_id)
);

-- =====================================================================
-- Gatilhos
-- =====================================================================

-- cria o perfil quando alguém se cadastra no Supabase Auth
create or replace function public.handle_new_user() returns trigger
language plpgsql security definer set search_path = public as $$
declare coins bigint;
begin
  select start_coins into coins from app_config where id = 1;
  insert into profiles (id, nick, email, balance)
  values (new.id, coalesce(new.raw_user_meta_data->>'nick', split_part(new.email, '@', 1)), new.email, coalesce(coins, 500));
  insert into transactions (user_id, delta, reason) values (new.id, coalesce(coins, 500), 'Bônus de boas-vindas');
  return new;
end $$;
drop trigger if exists on_auth_user_created on auth.users;
create trigger on_auth_user_created after insert on auth.users for each row execute function public.handle_new_user();

-- impede que o próprio usuário mude saldo / cargo / banimento
create or replace function public.protect_profile() returns trigger
language plpgsql security definer set search_path = public as $$
begin
  if current_setting('flowlabs.trusted', true) = 'on' then return new; end if;
  if new.balance <> old.balance then
    raise exception 'Saldo só muda por compra ou ajuste da equipe';
  end if;
  if new.last_daily is distinct from old.last_daily then
    raise exception 'Recompensa diária só pelo servidor';
  end if;
  if new.vip_until is distinct from old.vip_until and not is_staff() then
    raise exception 'Prazo de VIP só muda por código ou pela equipe';
  end if;
  if (new.role <> old.role or new.banned <> old.banned) and not is_admin() and not (is_staff() and new.role = old.role) then
    raise exception 'Sem permissão para alterar cargo/banimento';
  end if;
  return new;
end $$;
drop trigger if exists protect_profile on public.profiles;
create trigger protect_profile before update on public.profiles for each row execute function public.protect_profile();

-- mensagens de ticket: marca staff de verdade e atualiza status
create or replace function public.on_ticket_message() returns trigger
language plpgsql security definer set search_path = public as $$
begin
  new.staff := is_staff();
  new.author_id := auth.uid();
  update tickets set updated_at = now(), status = case when new.staff then 'respondido' else 'aberto' end where id = new.ticket_id;
  return new;
end $$;
drop trigger if exists on_ticket_message on public.ticket_messages;
create trigger on_ticket_message before insert on public.ticket_messages for each row execute function public.on_ticket_message();

-- chat: nick/cargo vêm do perfil, não do app
create or replace function public.on_chat_message() returns trigger
language plpgsql security definer set search_path = public as $$
declare p profiles;
begin
  select * into p from profiles where id = auth.uid();
  if p.banned then raise exception 'Conta suspensa'; end if;
  if not (select chat_enabled from app_config where id = 1) and p.role not in ('staff','admin') then
    raise exception 'O chat global está desativado no momento';
  end if;
  new.user_id := p.id; new.nick := p.nick; new.role := p.role;
  return new;
end $$;
drop trigger if exists on_chat_message on public.chat_messages;
create trigger on_chat_message before insert on public.chat_messages for each row execute function public.on_chat_message();

-- =====================================================================
-- Funções chamadas pelos apps (supabase.rpc)
-- =====================================================================

-- login por nick: devolve o e-mail para usar no signInWithPassword
create or replace function public.email_for_nick(p_nick text) returns text
language sql stable security definer set search_path = public as $$
  select email from profiles where lower(nick) = lower(p_nick) limit 1;
$$;
grant execute on function public.email_for_nick(text) to anon, authenticated;

-- compra atômica: confere saldo, desconta, registra compra e transação
create or replace function public.buy_item(p_item uuid) returns void
language plpgsql security definer set search_path = public as $$
declare it items; me profiles;
begin
  select * into me from profiles where id = auth.uid() for update;
  if me is null or me.banned then raise exception 'Conta inválida'; end if;
  select * into it from items where id = p_item and active;
  if it is null then raise exception 'Este item não está disponível'; end if;
  if exists (select 1 from purchases where user_id = me.id and item_id = it.id) then raise exception 'Você já possui este item'; end if;
  if me.balance < it.price then raise exception 'Saldo insuficiente'; end if;
  perform set_config('flowlabs.trusted', 'on', true);
  update profiles set balance = balance - it.price where id = me.id;
  insert into purchases (user_id, item_id, price_paid) values (me.id, it.id, it.price);
  insert into transactions (user_id, delta, reason) values (me.id, -it.price, 'Compra: ' || it.name);
  update items set sales = sales + 1 where id = it.id;
end $$;
grant execute on function public.buy_item(uuid) to authenticated;

-- resgatar código: moedas e/ou dias de VIP, 1 vez por conta
create or replace function public.redeem_code(p_code text) returns text
language plpgsql security definer set search_path = public as $$
declare c codes; me profiles; msg text := 'Você ganhou';
begin
  select * into me from profiles where id = auth.uid() for update;
  if me is null or me.banned then raise exception 'Conta inválida'; end if;
  select * into c from codes where code = upper(trim(p_code)) for update;
  if c is null or not c.active then raise exception 'Código inválido'; end if;
  if c.expires_at is not null and c.expires_at < now() then raise exception 'Este código expirou'; end if;
  if exists (select 1 from code_redemptions where code = c.code and user_id = me.id) then
    raise exception 'Você já resgatou este código';
  end if;
  if c.max_uses > 0 and c.uses >= c.max_uses then raise exception 'Este código já atingiu o limite de usos'; end if;
  perform set_config('flowlabs.trusted', 'on', true);
  if c.coins > 0 then
    update profiles set balance = balance + c.coins where id = me.id;
    insert into transactions (user_id, delta, reason) values (me.id, c.coins, 'Código ' || c.code);
    msg := msg || ' ' || c.coins || ' Flow Coins';
  end if;
  if c.vip_days > 0 and me.role in ('user', 'vip') then
    update profiles set role = 'vip',
      vip_until = greatest(now(), coalesce(vip_until, now())) + make_interval(days => c.vip_days)
      where id = me.id;
    msg := msg || case when c.coins > 0 then ' e ' else ' ' end || c.vip_days || ' dias de VIP';
  end if;
  update codes set uses = uses + 1 where code = c.code;
  insert into code_redemptions (code, user_id) values (c.code, me.id);
  return msg || '!';
end $$;
grant execute on function public.redeem_code(text) to authenticated;

-- recompensa diária (a cada 20 h)
create or replace function public.claim_daily() returns bigint
language plpgsql security definer set search_path = public as $$
declare me profiles; amount bigint;
begin
  select * into me from profiles where id = auth.uid() for update;
  if me is null or me.banned then raise exception 'Conta inválida'; end if;
  select daily_reward into amount from app_config where id = 1;
  if coalesce(amount, 0) <= 0 then raise exception 'Recompensa diária desativada'; end if;
  if me.last_daily is not null and me.last_daily > now() - interval '20 hours' then
    raise exception 'Próxima recompensa em %', to_char(me.last_daily + interval '20 hours' - now(), 'HH24"h "MI"min"');
  end if;
  perform set_config('flowlabs.trusted', 'on', true);
  update profiles set balance = balance + amount, last_daily = now() where id = me.id;
  insert into transactions (user_id, delta, reason) values (me.id, amount, 'Recompensa diária');
  return amount;
end $$;
grant execute on function public.claim_daily() to authenticated;

-- VIP vencido volta para membro (chame num cron do Supabase, ex.: a cada hora)
create or replace function public.expire_vips() returns int
language plpgsql security definer set search_path = public as $$
declare n int;
begin
  perform set_config('flowlabs.trusted', 'on', true);
  update profiles set role = 'user', vip_until = null where role = 'vip' and vip_until is not null and vip_until < now();
  get diagnostics n = row_count;
  return n;
end $$;
revoke execute on function public.expire_vips() from public;

-- ajuste de saldo pela equipe (app admin)
create or replace function public.admin_adjust_balance(p_user uuid, p_delta bigint, p_reason text) returns void
language plpgsql security definer set search_path = public as $$
begin
  if not is_staff() then raise exception 'Apenas a equipe'; end if;
  perform set_config('flowlabs.trusted', 'on', true);
  update profiles set balance = balance + p_delta where id = p_user;
  if (select balance from profiles where id = p_user) < 0 then raise exception 'O saldo não pode ficar negativo'; end if;
  insert into transactions (user_id, delta, reason, created_by) values (p_user, p_delta, p_reason, auth.uid());
end $$;
grant execute on function public.admin_adjust_balance(uuid, bigint, text) to authenticated;

-- =====================================================================
-- RLS
-- =====================================================================
alter table public.profiles        enable row level security;
alter table public.app_config      enable row level security;
alter table public.items           enable row level security;
alter table public.item_content    enable row level security;
alter table public.purchases       enable row level security;
alter table public.transactions    enable row level security;
alter table public.notices         enable row level security;
alter table public.tickets         enable row level security;
alter table public.ticket_messages enable row level security;
alter table public.chat_messages   enable row level security;
alter table public.codes           enable row level security;
alter table public.code_redemptions enable row level security;

create policy "perfil: ler o próprio ou equipe" on public.profiles for select using (id = auth.uid() or is_staff());
create policy "perfil: editar o próprio ou equipe" on public.profiles for update using (id = auth.uid() or is_staff());

create policy "config: todos leem" on public.app_config for select using (true);
create policy "config: equipe edita" on public.app_config for update using (is_staff());

create policy "itens: ativos ou equipe" on public.items for select using (active or is_staff());
create policy "itens: equipe cria" on public.items for insert with check (is_staff());
create policy "itens: equipe edita" on public.items for update using (is_staff());
create policy "itens: equipe apaga" on public.items for delete using (is_staff());

create policy "conteúdo: comprador ou equipe" on public.item_content for select
  using (is_staff() or exists (select 1 from purchases p where p.item_id = item_content.item_id and p.user_id = auth.uid()));
create policy "conteúdo: equipe escreve" on public.item_content for all using (is_staff()) with check (is_staff());

create policy "compras: próprias ou equipe" on public.purchases for select using (user_id = auth.uid() or is_staff());
create policy "transações: próprias ou equipe" on public.transactions for select using (user_id = auth.uid() or is_staff());

create policy "avisos: todos leem" on public.notices for select using (true);
create policy "avisos: equipe escreve" on public.notices for all using (is_staff()) with check (is_staff());

create policy "tickets: próprios ou equipe" on public.tickets for select using (user_id = auth.uid() or is_staff());
create policy "tickets: abrir o próprio" on public.tickets for insert with check (user_id = auth.uid());
create policy "tickets: dono ou equipe atualiza" on public.tickets for update using (user_id = auth.uid() or is_staff());

create policy "msgs ticket: ler" on public.ticket_messages for select
  using (is_staff() or exists (select 1 from tickets t where t.id = ticket_id and t.user_id = auth.uid()));
create policy "msgs ticket: enviar" on public.ticket_messages for insert
  with check (is_staff() or exists (select 1 from tickets t where t.id = ticket_id and t.user_id = auth.uid() and t.status <> 'fechado'));

create policy "chat: logados leem" on public.chat_messages for select using (auth.role() = 'authenticated');
create policy "chat: enviar como si" on public.chat_messages for insert with check (auth.role() = 'authenticated');
create policy "chat: equipe apaga" on public.chat_messages for delete using (is_staff());

create policy "códigos: só a equipe" on public.codes for all using (is_staff()) with check (is_staff());
create policy "resgates: próprios ou equipe" on public.code_redemptions for select using (user_id = auth.uid() or is_staff());

-- ---------- Storage: fotos de perfil ----------
insert into storage.buckets (id, name, public) values ('avatars', 'avatars', true) on conflict do nothing;
create policy "avatar: dono envia" on storage.objects for insert
  with check (bucket_id = 'avatars' and (storage.foldername(name))[1] = auth.uid()::text);
create policy "avatar: dono troca" on storage.objects for update
  using (bucket_id = 'avatars' and (storage.foldername(name))[1] = auth.uid()::text);

-- Depois de criar sua conta (cadastro pelo Supabase Auth com metadata {"nick":"Neves"}),
-- vire admin rodando estas duas linhas JUNTAS no SQL Editor:
--   select set_config('flowlabs.trusted', 'on', false);
--   update public.profiles set role = 'admin' where nick = 'Neves';
