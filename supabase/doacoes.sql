-- Limiar: envio anônimo de noites para melhorar o detector de REM. Separado da cópia cifrada e desligado por padrão.
-- Só números. Sem data, sem conta e sem ligação com o código de recuperação. Só quem administra o projeto lê.
create table public.limiar_doacoes (
  doador bytea not null check (length(doador) = 32),  -- hash de uma chave sorteada no celular
  noite text not null check (noite ~ '^[0-9a-f]{32}$'),  -- número sorteado, sem relação com a data
  dado jsonb not null,
  primary key (doador, noite)
);
-- Só a contagem do dia, para limitar abuso sem guardar quando cada noite chegou.
create table public.limiar_doacoes_dia (dia date primary key, n int not null default 0);
comment on table public.limiar_doacoes is 'App Limiar: noites enviadas com autorização. at=movimento, fc=batimento, rem=chance de REM, por época de 30 s; fases=[início, fim, fase] do Samsung Health, em épocas; fase 0 acordado, 1 leve, 2 profundo, 3 REM.';
alter table public.limiar_doacoes enable row level security;
alter table public.limiar_doacoes_dia enable row level security;
revoke all on public.limiar_doacoes, public.limiar_doacoes_dia from public, anon, authenticated;

create function public.limiar_doa(p_doador text, p_noite text, p_dado jsonb) returns void
language plpgsql security definer set search_path = '' as $$
declare v bytea; hoje int;
begin
  if p_doador is null or p_doador !~ '^[0-9a-f]{64}$' or p_noite is null or p_noite !~ '^[0-9a-f]{32}$' then raise exception 'chave_invalida'; end if;
  -- Aceita só o formato combinado. Nenhum texto passa, em nenhum nível.
  if p_dado is null or jsonb_typeof(p_dado) <> 'object' or length(p_dado::text) > 80000
    or (select array_agg(k order by k) from jsonb_object_keys(p_dado) k) is distinct from array['at', 'fases', 'fc', 'rem', 'v']
    or jsonb_path_exists(p_dado, 'strict $.** ? (@.type() == "string" || @.type() == "boolean")')
    or jsonb_typeof(p_dado->'v') <> 'number' or jsonb_typeof(p_dado->'at') <> 'array' or jsonb_typeof(p_dado->'fc') <> 'array' or jsonb_typeof(p_dado->'rem') <> 'array' or jsonb_typeof(p_dado->'fases') <> 'array'
    or jsonb_path_exists(p_dado, 'strict $.at[*] ? (@.type() == "object" || @.type() == "array")') or jsonb_path_exists(p_dado, 'strict $.fases[*] ? (@.type() != "array")') then raise exception 'formato'; end if;
  if jsonb_array_length(p_dado->'at') not between 1 and 2880 or jsonb_array_length(p_dado->'fc') <> jsonb_array_length(p_dado->'at') or jsonb_array_length(p_dado->'rem') <> jsonb_array_length(p_dado->'at') then raise exception 'formato'; end if;
  v := sha256(decode(p_doador, 'hex'));
  perform pg_catalog.pg_advisory_xact_lock(5419002);
  if exists (select 1 from public.limiar_doacoes d where d.doador = v and d.noite = p_noite) then return; end if;
  insert into public.limiar_doacoes_dia as x (dia, n) values (current_date, 1) on conflict (dia) do update set n = x.n + 1 returning x.n into hoje;
  if hoje > 500 or (select count(*) from public.limiar_doacoes d where d.doador = v) >= 400 or pg_catalog.pg_total_relation_size('public.limiar_doacoes') > 50000000 then raise exception 'doacoes_cheias'; end if;
  insert into public.limiar_doacoes (doador, noite, dado) values (v, p_noite, p_dado);
end $$;

create function public.limiar_desfaz(p_doador text) returns integer
language plpgsql security definer set search_path = '' as $$
declare n integer;
begin
  if p_doador is null or p_doador !~ '^[0-9a-f]{64}$' then raise exception 'chave_invalida'; end if;
  delete from public.limiar_doacoes d where d.doador = sha256(decode(p_doador, 'hex')); get diagnostics n = row_count; return n;
end $$;
revoke all on function public.limiar_doa(text, text, jsonb), public.limiar_desfaz(text) from public, authenticated;
grant execute on function public.limiar_doa(text, text, jsonb), public.limiar_desfaz(text) to anon;
