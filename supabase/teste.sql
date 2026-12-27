-- Confere limiar.sql num Postgres vazio: psql -v ON_ERROR_STOP=1 -f teste.sql
create role anon; create role authenticated; create role service_role;
alter default privileges in schema public grant all on tables to anon, authenticated; alter default privileges in schema public grant execute on functions to anon, authenticated;
\ir limiar.sql
\ir doacoes.sql
create function erra(q text, e text) returns void language plpgsql as $$ begin begin execute q; exception when others then if sqlerrm like '%'||e||'%' then return; end if; raise exception 'esperava %, veio %', e, sqlerrm; end; raise exception 'passou: %', q; end $$;
set role anon;
select erra('select * from limiar_cofres','permission denied'), erra('select * from limiar_itens','permission denied'), erra('insert into limiar_cofres(id) values (sha256(''a''))','permission denied');
select erra('select limiar_criar(''x'')','chave_invalida'), erra('select limiar_criar(null)','chave_invalida'), erra(format('select limiar_lista(%L)',repeat('a',64)),'sem_cofre'), erra(format('select limiar_envia(%L,%L,0,''b2s='')',repeat('a',64),repeat('1',64)),'sem_cofre');
select limiar_criar(repeat('a',64)), limiar_criar(repeat('a',64)), limiar_criar(repeat('b',64));
do $$ declare a text:=repeat('a',64); b text:=repeat('b',64); n text:=repeat('1',64); g text:=translate(encode(decode(repeat('00',290000),'hex'),'base64'),E'\n',''); begin
  assert limiar_envia(a,n,0,'b2k=')=1; assert limiar_envia(a,n,0,'b2k=')=-1; assert limiar_envia(a,n,1,'b2kh')=2; assert limiar_envia(a,n,null,'b2kh')=-1;
  assert (select dado from limiar_baixa(a,array[n]))='b2kh'; assert (select count(*) from limiar_baixa(b,array[n]))=0; assert limiar_lista(b)='[]';
  assert limiar_envia(a,n,2,null)=3; assert limiar_lista(a)=jsonb_build_array(jsonb_build_array(n,3,true));
  perform erra(format('select limiar_envia(%L,%L,0,%L)',a,repeat('2',64),repeat('A',400004)),'item_grande'); perform erra(format('select limiar_envia(%L,''../x'',0,''aa'')',a),'nome_invalido');
  for i in 1..34 loop perform limiar_envia(b,lpad(i::text,64,'0'),0,g); end loop; perform erra(format('select limiar_envia(%L,%L,0,%L)',b,repeat('3',64),g),'cofre_cheio');
end $$;
reset role;
do $$ begin assert (select bytes from limiar_cofres where id=sha256(decode(repeat('a',64),'hex')))=0; assert not exists(select 1 from limiar_cofres c where bytes<>(select coalesce(sum(length(dado)),0) from limiar_itens i where i.cofre=c.id)); end $$;
update limiar_cofres set bytes=99999999 where id=sha256(decode(repeat('b',64),'hex'));
set role anon; select erra(format('select limiar_envia(%L,%L,0,''b2tvaw=='')',repeat('a',64),repeat('4',64)),'nuvem_cheia');
select limiar_apaga(repeat('b',64)); do $$ begin for i in 1..99 loop perform limiar_criar(lpad(i::text,64,'0')); end loop; end $$;
select erra(format('select limiar_criar(%L)',repeat('c',64)),'muitos_cofres'); reset role;
do $$ begin assert (select count(*) from limiar_itens)=1; end $$;
set role authenticated; select erra(format('select limiar_criar(%L)',repeat('c',64)),'permission denied'); reset role;

-- Envio anônimo.
set role anon; select erra('select * from limiar_doacoes','permission denied'), erra('select * from limiar_doacoes_dia','permission denied');
do $$ declare a text:=repeat('a',64); n text:=repeat('1',32); ok jsonb:='{"v":1,"at":[0,0.5],"fc":[60,null],"rem":[null,0.4],"fases":[[0,1,2],[1,2,3]]}'; x text; begin
  perform limiar_doa(a,n,ok); perform limiar_doa(a,n,ok); perform limiar_doa(a,repeat('2',32),ok); perform limiar_doa(repeat('b',64),n,ok);
  foreach x in array array['null','[]','{}',(ok||'{"texto":1}')::text,(ok||'{"v":"oi"}')::text,(ok||'{"at":[1,"oi"]}')::text,(ok||'{"fases":[[0,1,"oi"]]}')::text,(ok||'{"fases":[{"a":1}]}')::text,(ok||'{"at":[[1],2]}')::text,(ok||'{"at":[1]}')::text,(ok||'{"at":[],"fc":[],"rem":[]}')::text,(ok-'fc')::text] loop
    perform erra(format('select limiar_doa(%L,%L,%L)',a,repeat('3',32),x),'formato'); end loop;
  perform erra(format('select limiar_doa(%L,''2026-12-27'',%L)',a,ok),'chave_invalida');
  assert limiar_desfaz(a)=2; assert limiar_desfaz(a)=0;
end $$; reset role;
do $$ begin assert (select count(*) from limiar_doacoes)=1; assert (select n from limiar_doacoes_dia)=3; end $$; update limiar_doacoes_dia set n=500;
set role anon; select erra(format('select limiar_doa(%L,%L,''{"v":1,"at":[0],"fc":[60],"rem":[0],"fases":[]}'')',repeat('a',64),repeat('4',32)),'doacoes_cheias'); reset role;
\echo TUDO CERTO
