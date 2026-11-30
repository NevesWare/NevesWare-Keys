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
  chat_muted_until timestamptz,          -- silenciado no chat até
  chat_banned boolean not null default false,
  warnings    int not null default 0,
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
  daily_reward        bigint not null default 50,
  apk_size            bigint not null default 0,
  slow_mode_sec       int not null default 0,
  banned_words        text not null default '',
  chat_images         boolean not null default true,
  pix_key             text not null default '',
  pix_key_type        text not null default 'aleatoria',
  pix_name            text not null default '',
  pix_city            text not null default '',
  pix_instructions    text not null default '',
  coin_shop_enabled   boolean not null default true
);
insert into public.app_config (id) values (1) on conflict do nothing;

-- ---------- loja ----------
create table if not exists public.items (
  id            uuid primary key default gen_random_uuid(),
  type          text not null check (type in ('script','jogo','apk','arquivo','zip','projeto','site','imagem','tabela','outro')),
  name          text not null,
  game          text not null default '',
  short_desc    text not null default '',
  description   text not null default '',
  version       text not null default '1.0',
  price         bigint not null default 0 check (price >= 0),
  old_price     bigint not null default 0 check (old_price >= 0),  -- preço "de" (promoção)
  badge         text not null default '',                          -- selo: NOVO, PROMO…
  file_path     text not null default '',   -- caminho no bucket privado "itens"
  file_name     text not null default '',
  file_mime     text not null default '',
  file_size     bigint not null default 0,
  cover_url     text not null default '',   -- imagem de capa (bucket público "capas")
  stock         int not null default 0 check (stock >= 0),          -- 0 = ilimitado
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
  order_id   uuid,  -- pedido de saldo ligado ao atendimento
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table if not exists public.ticket_messages (
  id         uuid primary key default gen_random_uuid(),
  ticket_id  uuid not null references public.tickets(id) on delete cascade,
  author_id  uuid not null references public.profiles(id),
  text       text not null default '' check (char_length(text) <= 4000),
  image_url  text not null default '',
  staff      boolean not null default false,
  created_at timestamptz not null default now()
);

-- ---------- chat global ----------
create table if not exists public.chat_messages (
  id         uuid primary key default gen_random_uuid(),
  user_id    uuid not null references public.profiles(id) on delete cascade,
  nick       text not null,
  role       text not null,
  text       text not null default '' check (char_length(text) <= 500),
  image_url  text not null default '',
  pinned     boolean not null default false,
  created_at timestamptz not null default now(),
  check (text <> '' or image_url <> '')
);

-- ---------- loja de saldo: packs vendidos por Pix ----------
create table if not exists public.coin_packs (
  id              uuid primary key default gen_random_uuid(),
  name            text not null,
  description     text not null default '',
  badge           text not null default '',
  status          text not null default 'disponivel' check (status in ('disponivel','esgotado','em_breve','indisponivel')),
  coins           bigint not null check (coins > 0),
  bonus_coins     bigint not null default 0 check (bonus_coins >= 0),
  price_cents     bigint not null check (price_cents > 0),
  old_price_cents bigint not null default 0 check (old_price_cents >= 0),
  stock           int not null default 0 check (stock >= 0),
  sold            int not null default 0,
  per_user        int not null default 0 check (per_user >= 0),
  sort_order      int not null default 0,
  featured        boolean not null default false,
  promo_ends_at   timestamptz,
  created_at      timestamptz not null default now(),
  updated_at      timestamptz not null default now()
);

create table if not exists public.orders (
  id             uuid primary key default gen_random_uuid(),
  user_id        uuid not null references public.profiles(id) on delete cascade,
  pack_id        uuid references public.coin_packs(id) on delete set null,
  pack_name      text not null,
  coins          bigint not null,
  price_cents    bigint not null,
  discount_cents bigint not null default 0,
  total_cents    bigint not null,
  promo_code     text not null default '',
  status         text not null default 'aguardando_pagamento'
                 check (status in ('aguardando_pagamento','comprovante_enviado','aprovado','recusado','cancelado')),
  ticket_id      uuid references public.tickets(id) on delete set null,
  redeem_code    text not null default '',
  note           text not null default '',
  created_at     timestamptz not null default now(),
  updated_at     timestamptz not null default now()
);
create index if not exists orders_user on public.orders(user_id);

-- ---------- denúncias do chat ----------
create table if not exists public.reports (
  id          uuid primary key default gen_random_uuid(),
  msg_id      uuid references public.chat_messages(id) on delete set null,
  msg_text    text not null default '',
  msg_user_id uuid references public.profiles(id) on delete cascade,
  reporter_id uuid not null references public.profiles(id) on delete cascade,
  reason      text not null default '',
  resolved    boolean not null default false,
  created_at  timestamptz not null default now(),
  unique (msg_id, reporter_id)
);

-- ---------- códigos (keys): saldo, item ou promocional ----------
create table if not exists public.codes (
  code        text primary key check (code = upper(code) and char_length(code) >= 4),
  kind        text not null default 'saldo' check (kind in ('saldo','item','promo')),
  item_id     uuid,          -- item liberado (item) ou alvo do desconto (promo: item ou pack; null = todos)
  applies_to  text not null default 'itens' check (applies_to in ('itens','packs','tudo')),
  owner_id    uuid references public.profiles(id) on delete cascade,  -- só esta conta resgata (códigos de pedidos)
  coins       bigint not null default 0 check (coins >= 0),
  vip_days    int not null default 0 check (vip_days >= 0),
  discount_pct   int not null default 0 check (discount_pct between 0 and 100),
  discount_fixed bigint not null default 0 check (discount_fixed >= 0),
  max_uses    int not null default 1 check (max_uses >= 0),     -- 0 = ilimitado
  per_account int not null default 1 check (per_account >= 0),  -- 0 = ilimitado
  max_devices int not null default 0 check (max_devices >= 0),  -- 0 = ilimitado
  min_account_age_days int not null default 0,
  new_accounts_only boolean not null default false,
  uses        int not null default 0,
  expires_at  timestamptz,
  active      boolean not null default true,
  note        text not null default '',
  created_at  timestamptz not null default now(),
  check ((kind = 'saldo' and (coins > 0 or vip_days > 0))
      or (kind = 'item' and item_id is not null)
      or (kind = 'promo' and (discount_pct > 0 or discount_fixed > 0)))
);

create table if not exists public.code_redemptions (
  id         uuid primary key default gen_random_uuid(),
  code       text not null references public.codes(code) on delete cascade,
  user_id    uuid not null references public.profiles(id) on delete cascade,
  device_id  text not null default '',
  created_at timestamptz not null default now()
);
create index if not exists code_redemptions_code on public.code_redemptions(code);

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
  if (new.chat_muted_until is distinct from old.chat_muted_until or new.chat_banned <> old.chat_banned
      or new.warnings <> old.warnings) and not is_staff() then
    raise exception 'Só a equipe modera o chat';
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
  -- foto enviada pelo cliente num atendimento de pedido = comprovante
  if not new.staff and new.image_url <> '' then
    update orders set status = 'comprovante_enviado', updated_at = now()
     where status = 'aguardando_pagamento' and id = (select order_id from tickets where id = new.ticket_id);
  end if;
  return new;
end $$;
drop trigger if exists on_ticket_message on public.ticket_messages;
create trigger on_ticket_message before insert on public.ticket_messages for each row execute function public.on_ticket_message();

-- chat: nick/cargo vêm do perfil; aplica silêncio, ban, modo lento, imagens e palavras bloqueadas
create or replace function public.on_chat_message() returns trigger
language plpgsql security definer set search_path = public as $$
declare p profiles; cfg app_config; last_at timestamptz; w text;
begin
  select * into p from profiles where id = auth.uid();
  select * into cfg from app_config where id = 1;
  if p.banned then raise exception 'Conta suspensa'; end if;
  if p.role not in ('staff','admin') then
    if not cfg.chat_enabled then raise exception 'O chat global está desativado no momento'; end if;
    if p.chat_banned then raise exception 'Você foi banido do chat'; end if;
    if p.chat_muted_until is not null and p.chat_muted_until > now() then raise exception 'Você está silenciado no chat'; end if;
    if new.image_url <> '' and not cfg.chat_images then raise exception 'Envio de imagens desativado no chat'; end if;
    if cfg.slow_mode_sec > 0 then
      select max(created_at) into last_at from chat_messages where user_id = p.id;
      if last_at is not null and last_at > now() - make_interval(secs => cfg.slow_mode_sec) then
        raise exception 'Modo lento: aguarde alguns segundos';
      end if;
    end if;
  end if;
  foreach w in array string_to_array(cfg.banned_words, ',') loop
    w := trim(w);
    if w <> '' then new.text := regexp_replace(new.text, w, repeat('*', char_length(w)), 'gi'); end if;
  end loop;
  new.user_id := p.id; new.nick := p.nick; new.role := p.role;
  if p.role not in ('staff','admin') then new.pinned := false; end if;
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

-- confere validade e limites de um código (total, por conta, aparelhos, idade da conta)
create or replace function public.code_check(c codes, me profiles, p_device text) returns void
language plpgsql security definer set search_path = public as $$
declare age int;
begin
  if c is null or not c.active then raise exception 'Código inválido'; end if;
  if c.expires_at is not null and c.expires_at < now() then raise exception 'Este código expirou'; end if;
  if c.per_account > 0 and (select count(*) from code_redemptions where code = c.code and user_id = me.id) >= c.per_account then
    raise exception 'Você já usou este código';
  end if;
  if c.max_uses > 0 and c.uses >= c.max_uses then raise exception 'Este código já atingiu o limite de usos'; end if;
  if c.max_devices > 0 and coalesce(p_device, '') <> ''
     and not exists (select 1 from code_redemptions where code = c.code and device_id = p_device)
     and (select count(distinct device_id) from code_redemptions where code = c.code and device_id <> '') >= c.max_devices then
    raise exception 'Limite de aparelhos deste código atingido';
  end if;
  age := extract(day from now() - me.created_at);
  if c.min_account_age_days > 0 and age < c.min_account_age_days then
    raise exception 'Sua conta precisa ter pelo menos % dias', c.min_account_age_days;
  end if;
  if c.new_accounts_only and age > 7 then raise exception 'Código só para contas novas'; end if;
end $$;
revoke execute on function public.code_check(codes, profiles, text) from public;

-- preço com código promocional (para mostrar antes de comprar)
create or replace function public.quote_item(p_item uuid, p_promo text default '') returns json
language plpgsql security definer set search_path = public as $$
declare it items; c codes; me profiles; off bigint := 0;
begin
  select * into me from profiles where id = auth.uid();
  select * into it from items where id = p_item and active;
  if it is null then raise exception 'Este item não está disponível'; end if;
  if coalesce(trim(p_promo), '') <> '' then
    select * into c from codes where code = upper(trim(p_promo));
    if c is null or c.kind <> 'promo' then raise exception 'Código promocional inválido'; end if;
    if c.applies_to = 'packs' then raise exception 'Este código vale só na loja de saldo'; end if;
    perform code_check(c, me, '');
    if c.item_id is not null and c.item_id <> it.id then raise exception 'Este código não vale para este item'; end if;
    off := case when c.discount_pct > 0 then it.price * c.discount_pct / 100 else c.discount_fixed end;
    off := least(it.price, greatest(0, off));
  end if;
  return json_build_object('original', it.price, 'discount', off, 'total', it.price - off, 'code', coalesce(c.code, ''));
end $$;
grant execute on function public.quote_item(uuid, text) to authenticated;

-- compra atômica com promo e estoque
create or replace function public.buy_item(p_item uuid, p_promo text default '', p_device text default '') returns void
language plpgsql security definer set search_path = public as $$
declare it items; me profiles; q json; total bigint; pcode text;
begin
  select * into me from profiles where id = auth.uid() for update;
  if me is null or me.banned then raise exception 'Conta inválida'; end if;
  select * into it from items where id = p_item and active for update;
  if it is null then raise exception 'Este item não está disponível'; end if;
  if it.stock > 0 and it.sales >= it.stock then raise exception 'Esgotado'; end if;
  if exists (select 1 from purchases where user_id = me.id and item_id = it.id) then raise exception 'Você já possui este item'; end if;
  q := quote_item(p_item, p_promo);
  total := (q->>'total')::bigint;
  pcode := q->>'code';
  if me.balance < total then raise exception 'Saldo insuficiente'; end if;
  perform set_config('flowlabs.trusted', 'on', true);
  update profiles set balance = balance - total where id = me.id;
  insert into purchases (user_id, item_id, price_paid) values (me.id, it.id, total);
  insert into transactions (user_id, delta, reason) values (me.id, -total, 'Compra: ' || it.name || case when pcode <> '' then ' (' || pcode || ')' else '' end);
  update items set sales = sales + 1 where id = it.id;
  if pcode <> '' then
    update codes set uses = uses + 1 where code = pcode;
    insert into code_redemptions (code, user_id, device_id) values (pcode, me.id, coalesce(p_device, ''));
  end if;
end $$;
grant execute on function public.buy_item(uuid, text, text) to authenticated;

-- resgatar código de saldo/VIP ou de item
create or replace function public.redeem_code(p_code text, p_device text default '') returns text
language plpgsql security definer set search_path = public as $$
declare c codes; me profiles; it items; msg text := 'Você ganhou';
begin
  select * into me from profiles where id = auth.uid() for update;
  if me is null or me.banned then raise exception 'Conta inválida'; end if;
  select * into c from codes where code = upper(trim(p_code)) for update;
  if c is null then raise exception 'Código inválido'; end if;
  if c.kind = 'promo' then raise exception 'Este é um código promocional: use na hora de comprar'; end if;
  if c.owner_id is not null and c.owner_id <> me.id then raise exception 'Este código pertence a outra conta'; end if;
  perform code_check(c, me, p_device);
  perform set_config('flowlabs.trusted', 'on', true);
  if c.kind = 'item' then
    select * into it from items where id = c.item_id;
    if exists (select 1 from purchases where user_id = me.id and item_id = it.id) then raise exception 'Você já tem "%"', it.name; end if;
    insert into purchases (user_id, item_id, price_paid) values (me.id, it.id, 0);
    insert into transactions (user_id, delta, reason) values (me.id, 0, 'Código ' || c.code || ': ' || it.name);
    msg := '"' || it.name || '" foi liberado na sua Biblioteca';
  else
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
  end if;
  update codes set uses = uses + 1 where code = c.code;
  insert into code_redemptions (code, user_id, device_id) values (c.code, me.id, coalesce(p_device, ''));
  return msg || '!';
end $$;
grant execute on function public.redeem_code(text, text) to authenticated;

-- ---------- loja de saldo ----------
create or replace function public.quote_pack(p_pack uuid, p_promo text default '') returns json
language plpgsql security definer set search_path = public as $$
declare pk coin_packs; c codes; me profiles; off bigint := 0;
begin
  select * into me from profiles where id = auth.uid();
  select * into pk from coin_packs where id = p_pack;
  if pk is null then raise exception 'Pack não encontrado'; end if;
  if coalesce(trim(p_promo), '') <> '' then
    select * into c from codes where code = upper(trim(p_promo));
    if c is null or c.kind <> 'promo' then raise exception 'Código promocional inválido'; end if;
    if c.applies_to = 'itens' then raise exception 'Este código vale só para itens da loja'; end if;
    perform code_check(c, me, '');
    if c.item_id is not null and c.item_id <> pk.id then raise exception 'Este código não vale para este pack'; end if;
    off := case when c.discount_pct > 0 then pk.price_cents * c.discount_pct / 100 else c.discount_fixed * 100 end;
    off := least(pk.price_cents - 1, greatest(0, off));
  end if;
  return json_build_object('original', pk.price_cents, 'discount', off, 'total', pk.price_cents - off, 'code', coalesce(c.code, ''));
end $$;
grant execute on function public.quote_pack(uuid, text) to authenticated;

-- cria o pedido + atendimento com as instruções do Pix; devolve o id do pedido
create or replace function public.create_order(p_pack uuid, p_promo text default '') returns uuid
language plpgsql security definer set search_path = public as $$
declare me profiles; pk coin_packs; cfg app_config; q json; o_id uuid; t_id uuid; mine int; open_n int; total bigint;
begin
  select * into me from profiles where id = auth.uid();
  if me is null or me.banned then raise exception 'Conta inválida'; end if;
  select * into cfg from app_config where id = 1;
  if not cfg.coin_shop_enabled then raise exception 'A loja de saldo está fechada no momento'; end if;
  if cfg.pix_key = '' then raise exception 'Pagamento ainda não configurado pela equipe'; end if;
  select * into pk from coin_packs where id = p_pack for update;
  if pk is null or pk.status <> 'disponivel' or (pk.stock > 0 and pk.sold >= pk.stock) then
    raise exception 'Este pack não está disponível';
  end if;
  select count(*) into mine from orders where user_id = me.id and pack_id = pk.id and status in ('aguardando_pagamento','comprovante_enviado','aprovado');
  if pk.per_user > 0 and mine >= pk.per_user then raise exception 'Limite de % por conta neste pack', pk.per_user; end if;
  select count(*) into open_n from orders where user_id = me.id and status in ('aguardando_pagamento','comprovante_enviado');
  if open_n >= 3 then raise exception 'Você já tem pedidos aguardando. Finalize ou cancele antes de abrir outro.'; end if;
  q := quote_pack(p_pack, p_promo);
  total := (q->>'total')::bigint;
  insert into tickets (user_id, subject) values (me.id, 'Pedido ' || pk.name) returning id into t_id;
  insert into orders (user_id, pack_id, pack_name, coins, price_cents, discount_cents, total_cents, promo_code, ticket_id)
  values (me.id, pk.id, pk.name, pk.coins + pk.bonus_coins, pk.price_cents, (q->>'discount')::bigint, total, q->>'code', t_id)
  returning id into o_id;
  update tickets set order_id = o_id where id = t_id;
  insert into ticket_messages (ticket_id, author_id, text, staff) values
    (t_id, me.id, 'Quero comprar o pack ' || pk.name || ' por R$ ' || to_char(total / 100.0, 'FM999G990D00'), false);
  return o_id;
end $$;
grant execute on function public.create_order(uuid, text) to authenticated;

-- equipe aprova: cria código de saldo de uso único preso ao comprador e responde no atendimento
create or replace function public.approve_order(p_order uuid) returns text
language plpgsql security definer set search_path = public as $$
declare o orders; code_txt text; abc text := 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789'; i int;
begin
  if not is_staff() then raise exception 'Apenas a equipe'; end if;
  select * into o from orders where id = p_order for update;
  if o is null or o.status not in ('aguardando_pagamento','comprovante_enviado') then raise exception 'Pedido já finalizado'; end if;
  loop
    code_txt := 'PIX-';
    for i in 1..8 loop
      if i = 5 then code_txt := code_txt || '-'; end if;
      code_txt := code_txt || substr(abc, 1 + floor(random() * length(abc))::int, 1);
    end loop;
    exit when not exists (select 1 from codes where code = code_txt);
  end loop;
  insert into codes (code, kind, coins, max_uses, per_account, owner_id, note)
  values (code_txt, 'saldo', o.coins, 1, 1, o.user_id, 'Pedido ' || o.id);
  update orders set status = 'aprovado', redeem_code = code_txt, updated_at = now() where id = o.id;
  update coin_packs set sold = sold + 1 where id = o.pack_id;
  if o.promo_code <> '' then
    update codes set uses = uses + 1 where code = o.promo_code;
    insert into code_redemptions (code, user_id) values (o.promo_code, o.user_id);
  end if;
  insert into ticket_messages (ticket_id, author_id, text) values
    (o.ticket_id, auth.uid(), 'Pagamento confirmado! Seu código de resgate: ' || code_txt);
  return code_txt;
end $$;
grant execute on function public.approve_order(uuid) to authenticated;

create or replace function public.reject_order(p_order uuid, p_reason text default '') returns void
language plpgsql security definer set search_path = public as $$
declare o orders;
begin
  if not is_staff() then raise exception 'Apenas a equipe'; end if;
  select * into o from orders where id = p_order for update;
  if o is null or o.status not in ('aguardando_pagamento','comprovante_enviado') then raise exception 'Pedido já finalizado'; end if;
  update orders set status = 'recusado', note = coalesce(p_reason, ''), updated_at = now() where id = o.id;
  insert into ticket_messages (ticket_id, author_id, text) values
    (o.ticket_id, auth.uid(), 'Pedido recusado' || case when coalesce(p_reason, '') <> '' then ': ' || p_reason else '.' end);
end $$;
grant execute on function public.reject_order(uuid, text) to authenticated;

create or replace function public.cancel_order(p_order uuid) returns void
language plpgsql security definer set search_path = public as $$
begin
  update orders set status = 'cancelado', updated_at = now()
   where id = p_order and user_id = auth.uid() and status in ('aguardando_pagamento','comprovante_enviado');
  if not found then raise exception 'Pedido não encontrado ou já finalizado'; end if;
  update tickets set status = 'fechado' where id = (select ticket_id from orders where id = p_order);
end $$;
grant execute on function public.cancel_order(uuid) to authenticated;

-- equipe: dar ou tirar um item de uma conta
create or replace function public.grant_item(p_user uuid, p_item uuid, p_give boolean) returns void
language plpgsql security definer set search_path = public as $$
begin
  if not is_staff() then raise exception 'Apenas a equipe'; end if;
  if p_give then
    insert into purchases (user_id, item_id, price_paid) values (p_user, p_item, 0) on conflict do nothing;
  else
    delete from purchases where user_id = p_user and item_id = p_item;
  end if;
end $$;
grant execute on function public.grant_item(uuid, uuid, boolean) to authenticated;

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
alter table public.reports          enable row level security;
alter table public.coin_packs       enable row level security;
alter table public.orders           enable row level security;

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
create policy "chat: equipe fixa" on public.chat_messages for update using (is_staff());

create policy "packs: visíveis ou equipe" on public.coin_packs for select using (status <> 'indisponivel' or is_staff());
create policy "packs: equipe gerencia" on public.coin_packs for all using (is_staff()) with check (is_staff());
create policy "pedidos: próprios ou equipe" on public.orders for select using (user_id = auth.uid() or is_staff());

create policy "denúncias: enviar" on public.reports for insert with check (reporter_id = auth.uid());
create policy "denúncias: equipe vê" on public.reports for select using (is_staff() or reporter_id = auth.uid());
create policy "denúncias: equipe resolve" on public.reports for update using (is_staff());

create policy "códigos: só a equipe" on public.codes for all using (is_staff()) with check (is_staff());
create policy "resgates: próprios ou equipe" on public.code_redemptions for select using (user_id = auth.uid() or is_staff());

-- ---------- Storage ----------
-- avatars, capas, chat, suporte, apk: públicos para leitura. itens: PRIVADO (só quem comprou baixa).
insert into storage.buckets (id, name, public) values
  ('avatars', 'avatars', true), ('capas', 'capas', true), ('chat', 'chat', true),
  ('suporte', 'suporte', true), ('apk', 'apk', true), ('itens', 'itens', false)
on conflict do nothing;
create policy "avatar: dono envia" on storage.objects for insert
  with check (bucket_id = 'avatars' and (storage.foldername(name))[1] = auth.uid()::text);
create policy "avatar: dono troca" on storage.objects for update
  using (bucket_id = 'avatars' and (storage.foldername(name))[1] = auth.uid()::text);
create policy "chat/suporte: envia na própria pasta" on storage.objects for insert
  with check (bucket_id in ('chat', 'suporte') and (storage.foldername(name))[1] = auth.uid()::text);
create policy "equipe: envia apk, itens e capas" on storage.objects for insert
  with check (bucket_id in ('apk', 'itens', 'capas') and is_staff());
create policy "equipe: troca/apaga arquivos" on storage.objects for delete
  using (bucket_id in ('apk', 'itens', 'capas', 'chat', 'suporte') and is_staff());
create policy "itens: baixa quem comprou" on storage.objects for select
  using (bucket_id = 'itens' and (is_staff() or exists (
    select 1 from items i join purchases p on p.item_id = i.id
    where p.user_id = auth.uid() and i.file_path = storage.objects.name)));

-- ---------- dados iniciais da loja de saldo (edite pelo app admin) ----------
insert into public.coin_packs (name, description, badge, coins, bonus_coins, price_cents, old_price_cents, sort_order, featured)
select * from (values
  ('Pack Inicial', 'Para começar na loja', '', 500::bigint, 0::bigint, 490::bigint, 0::bigint, 1, false),
  ('Pack Popular', 'Inclui +200 Flow Coins de bônus', 'MAIS VENDIDO', 1200, 200, 990, 1290, 2, true),
  ('Pack Pro', 'Inclui +750 Flow Coins de bônus', 'MELHOR CUSTO', 3000, 750, 2490, 0, 3, false),
  ('Pack Lendário', 'Inclui +2.500 Flow Coins de bônus', '', 8000, 2500, 5990, 0, 4, false)
) v where not exists (select 1 from public.coin_packs);

-- Depois de criar sua conta (cadastro pelo Supabase Auth com metadata {"nick":"Neves"}),
-- vire admin rodando estas duas linhas JUNTAS no SQL Editor:
--   select set_config('flowlabs.trusted', 'on', false);
--   update public.profiles set role = 'admin' where nick = 'Neves';
