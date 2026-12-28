-- Rumo: localização ao vivo, cifrada no celular. Tudo aqui começa com rumo_ e não toca em nada dos outros apps do projeto.
-- O servidor não consegue ler onde a pessoa está: só quem tem o código decifra. Os pontos somem depois de 48 horas.
create table public.rumo_rastros (
  id bytea primary key check (length(id) = 32),
  escrita bytea not null unique check (length(escrita) = 32),
  criado timestamptz not null default now(),
  visto timestamptz not null default now()
);
create table public.rumo_pontos (
  n bigint generated always as identity primary key,
  rastro bytea not null references public.rumo_rastros(id) on delete cascade,
  quando timestamptz not null default now(),
  dado bytea not null check (length(dado) between 29 and 400)
);
create index rumo_pontos_rastro on public.rumo_pontos (rastro, n);
create index rumo_pontos_quando on public.rumo_pontos (quando);
comment on table public.rumo_rastros is 'App Rumo: hash das chaves de leitura e de escrita de cada compartilhamento.';
comment on table public.rumo_pontos is 'App Rumo: posições cifradas no celular, guardadas por até 48 horas.';
-- Sem políticas de propósito: só as funções abaixo entram.
alter table public.rumo_rastros enable row level security;
alter table public.rumo_pontos enable row level security;
revoke all on public.rumo_rastros, public.rumo_pontos from public, anon, authenticated;

create function public.rumo_cria(p_le text, p_escreve text) returns void
language plpgsql security definer set search_path = '' as $$
begin
  if p_le is null or p_le !~ '^[0-9a-f]{64}$' or p_escreve is null or p_escreve !~ '^[0-9a-f]{64}$' then raise exception 'chave_invalida'; end if;
  perform pg_catalog.pg_advisory_xact_lock(5419002);
  delete from public.rumo_pontos where quando < now() - interval '48 hours';
  delete from public.rumo_rastros where visto < now() - interval '30 days';
  if (select count(*) from public.rumo_rastros) >= 500 or (select count(*) from public.rumo_rastros where criado > now() - interval '1 day') >= 100 then raise exception 'cheio'; end if;
  insert into public.rumo_rastros (id, escrita) values (sha256(decode(p_le, 'hex')), sha256(decode(p_escreve, 'hex')));
end $$;

create function public.rumo_envia(p_escreve text, p_dados text[]) returns integer
language plpgsql security definer set search_path = '' as $$
declare v bytea;
begin
  if p_escreve is null or p_escreve !~ '^[0-9a-f]{64}$' then raise exception 'chave_invalida'; end if;
  if coalesce(cardinality(p_dados), 0) not between 1 and 50 then raise exception 'quantidade'; end if;
  update public.rumo_rastros r set visto = now() where r.escrita = sha256(decode(p_escreve, 'hex')) returning r.id into v;
  if v is null then raise exception 'sem_rastro'; end if;
  if exists (select 1 from unnest(p_dados) x where x is null or length(x) > 560) then raise exception 'item_grande'; end if;
  insert into public.rumo_pontos (rastro, dado) select v, decode(x, 'base64') from unnest(p_dados) with ordinality u(x, o) order by o;
  delete from public.rumo_pontos p where p.rastro = v and (p.quando < now() - interval '48 hours'
    or p.n <= (select q.n from public.rumo_pontos q where q.rastro = v order by q.n desc offset 3000 limit 1));
  return cardinality(p_dados);
end $$;

-- Devolve [[n, dado]] do mais antigo ao mais novo, até 1000 por vez.
create function public.rumo_ve(p_le text, p_desde bigint default 0) returns jsonb
language plpgsql security definer set search_path = '' as $$
declare v bytea;
begin
  if p_le is null or p_le !~ '^[0-9a-f]{64}$' then raise exception 'chave_invalida'; end if;
  select r.id into v from public.rumo_rastros r where r.id = sha256(decode(p_le, 'hex'));
  if v is null then raise exception 'sem_rastro'; end if;
  return (select coalesce(jsonb_agg(jsonb_build_array(t.n, translate(encode(t.dado, 'base64'), E'\n', '')) order by t.n), '[]'::jsonb)
    from (select p.n, p.dado from public.rumo_pontos p where p.rastro = v and p.n > coalesce(p_desde, 0) and p.quando > now() - interval '48 hours' order by p.n limit 1000) t);
end $$;

create function public.rumo_apaga(p_escreve text) returns void
language plpgsql security definer set search_path = '' as $$
begin
  if p_escreve is null or p_escreve !~ '^[0-9a-f]{64}$' then raise exception 'chave_invalida'; end if;
  delete from public.rumo_rastros r where r.escrita = sha256(decode(p_escreve, 'hex'));
end $$;

revoke all on function public.rumo_cria(text, text), public.rumo_envia(text, text[]), public.rumo_ve(text, bigint), public.rumo_apaga(text) from public;
grant execute on function public.rumo_cria(text, text), public.rumo_envia(text, text[]), public.rumo_ve(text, bigint), public.rumo_apaga(text) to anon, authenticated;
