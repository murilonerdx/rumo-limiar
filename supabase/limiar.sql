-- Limiar: cópia de segurança criptografada. Tudo aqui começa com limiar_ e não toca em nada dos outros apps do projeto.
-- Não há usuários: cada pessoa tem um código, que nunca sai do celular. O app envia só uma chave derivada dele,
-- e o banco guarda o hash dessa chave. Os dados chegam cifrados, com nomes também cifrados.

create table public.limiar_cofres (
  id bytea primary key check (length(id) = 32),
  bytes bigint not null default 0 check (bytes >= 0),
  criado timestamptz not null default now(),
  visto timestamptz not null default now()
);
create table public.limiar_itens (
  cofre bytea not null references public.limiar_cofres(id) on delete cascade,
  nome text not null check (nome ~ '^[0-9a-f]{64}$'),
  versao bigint not null default 1,
  dado bytea,  -- nulo quando o item foi apagado
  primary key (cofre, nome)
);
comment on table public.limiar_cofres is 'App Limiar: um cofre por código de recuperação. Só o hash da chave de acesso.';
comment on table public.limiar_itens is 'App Limiar: noites, relatos e ajustes, cifrados no celular.';

-- Sem políticas de propósito: ninguém lê ou escreve direto, só pelas funções abaixo.
alter table public.limiar_cofres enable row level security;
alter table public.limiar_itens enable row level security;
revoke all on public.limiar_cofres, public.limiar_itens from public, anon, authenticated;

create function public.limiar_criar(p_chave text) returns void
language plpgsql security definer set search_path = '' as $$
begin
  if p_chave is null or p_chave !~ '^[0-9a-f]{64}$' then raise exception 'chave_invalida'; end if;
  -- Uma criação por vez, para os limites valerem.
  perform pg_catalog.pg_advisory_xact_lock(5419001);
  if (select count(*) from public.limiar_cofres where criado > now() - interval '1 day') >= 100 then raise exception 'muitos_cofres'; end if;
  insert into public.limiar_cofres (id) values (sha256(decode(p_chave, 'hex'))) on conflict do nothing;
end $$;

-- Devolve [[nome, versão, apagado]] num valor só: a API do projeto corta listas acima de 1000 linhas.
create function public.limiar_lista(p_chave text) returns jsonb
language plpgsql security definer set search_path = '' as $$
declare v bytea;
begin
  if p_chave is null or p_chave !~ '^[0-9a-f]{64}$' then raise exception 'chave_invalida'; end if;
  update public.limiar_cofres c set visto = now() where c.id = sha256(decode(p_chave, 'hex')) returning c.id into v;
  if v is null then raise exception 'sem_cofre'; end if;
  return (select coalesce(jsonb_agg(jsonb_build_array(i.nome, i.versao, i.dado is null)), '[]'::jsonb) from public.limiar_itens i where i.cofre = v);
end $$;

create function public.limiar_baixa(p_chave text, p_nomes text[]) returns table (nome text, versao bigint, dado text)
language plpgsql security definer set search_path = '' as $$
begin
  if p_chave is null or p_chave !~ '^[0-9a-f]{64}$' then raise exception 'chave_invalida'; end if;
  if coalesce(cardinality(p_nomes), 0) > 25 then raise exception 'muitos_itens'; end if;
  return query select i.nome, i.versao, translate(encode(i.dado, 'base64'), E'\n', '') from public.limiar_itens i
    where i.cofre = sha256(decode(p_chave, 'hex')) and i.nome = any (p_nomes);
end $$;

-- Grava se a versão ainda for a que o celular conhece (0 = não existia). Devolve a nova versão, ou -1 se outro celular mudou antes.
create function public.limiar_envia(p_chave text, p_nome text, p_base bigint, p_dado text) returns bigint
language plpgsql security definer set search_path = '' as $$
declare v bytea; usados bigint; novo bytea; tam bigint; antes bigint; atual bigint;
begin
  if p_chave is null or p_chave !~ '^[0-9a-f]{64}$' then raise exception 'chave_invalida'; end if;
  if p_nome is null or p_nome !~ '^[0-9a-f]{64}$' then raise exception 'nome_invalido'; end if;
  if length(p_dado) > 400000 then raise exception 'item_grande'; end if;
  novo := decode(p_dado, 'base64'); tam := coalesce(length(novo), 0);
  select c.id, c.bytes into v, usados from public.limiar_cofres c where c.id = sha256(decode(p_chave, 'hex')) for update;
  if v is null then raise exception 'sem_cofre'; end if;
  select i.versao, coalesce(length(i.dado), 0) into atual, antes from public.limiar_itens i where i.cofre = v and i.nome = p_nome;
  if coalesce(atual, 0) <> coalesce(p_base, 0) then return -1; end if;
  antes := coalesce(antes, 0);
  if tam > antes then
    -- 10 MB por pessoa e 100 MB no total: o banco é dividido com outros apps.
    if usados + tam - antes > 10000000 then raise exception 'cofre_cheio'; end if;
    if (select sum(c.bytes) from public.limiar_cofres c) + tam - antes > 100000000 then raise exception 'nuvem_cheia'; end if;
  end if;
  if atual is null then
    if (select count(*) from public.limiar_itens i where i.cofre = v) >= 5000 then raise exception 'cofre_cheio'; end if;
    insert into public.limiar_itens (cofre, nome, dado) values (v, p_nome, novo); atual := 0;
  else update public.limiar_itens i set dado = novo, versao = atual + 1 where i.cofre = v and i.nome = p_nome; end if;
  update public.limiar_cofres c set bytes = usados + tam - antes, visto = now() where c.id = v;
  return atual + 1;
end $$;

create function public.limiar_apaga(p_chave text) returns void
language plpgsql security definer set search_path = '' as $$
begin
  if p_chave is null or p_chave !~ '^[0-9a-f]{64}$' then raise exception 'chave_invalida'; end if;
  delete from public.limiar_cofres c where c.id = sha256(decode(p_chave, 'hex'));
end $$;

revoke all on function public.limiar_criar(text), public.limiar_lista(text), public.limiar_baixa(text, text[]), public.limiar_envia(text, text, bigint, text), public.limiar_apaga(text) from public, authenticated;
grant execute on function public.limiar_criar(text), public.limiar_lista(text), public.limiar_baixa(text, text[]), public.limiar_envia(text, text, bigint, text), public.limiar_apaga(text) to anon;
