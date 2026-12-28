create role anon; create role authenticated;
\ir rumo.sql
set role anon;
do $$ declare a text := repeat('a1', 32); b text := repeat('b2', 32); d text := encode(decode(repeat('cc', 60), 'hex'), 'base64'); r jsonb; ok int := 0;
begin
  perform public.rumo_cria(a, b); assert public.rumo_envia(b, array[d, d, d]) = 3; r := public.rumo_ve(a, 0); assert jsonb_array_length(r) = 3;
  assert jsonb_array_length(public.rumo_ve(a, (r->1->>0)::bigint)) = 1;
  begin perform public.rumo_envia(a, array[d]); exception when others then assert sqlerrm = 'sem_rastro'; ok := ok + 1; end; -- quem lê não escreve
  begin perform public.rumo_ve(b, 0); exception when others then assert sqlerrm = 'sem_rastro'; ok := ok + 1; end;
  begin perform public.rumo_cria(a, repeat('d4', 32)); exception when unique_violation then ok := ok + 1; end; -- não toma o lugar de outro
  begin perform count(*) from public.rumo_pontos; exception when insufficient_privilege then ok := ok + 1; end;
  begin perform public.rumo_envia(b, array[repeat('A', 600)]); exception when others then ok := ok + 1; end;
  begin perform public.rumo_envia(b, array_fill(d, array[51])); exception when others then ok := ok + 1; end;
  begin perform public.rumo_ve(null, 0); exception when others then ok := ok + 1; end;
  assert ok = 7, ok::text;
  for i in 1..70 loop perform public.rumo_envia(b, array_fill(d, array[50])); end loop;
end $$;
reset role;
do $$ begin assert (select count(*) from public.rumo_pontos) = 3000, 'teto'; update public.rumo_pontos set quando = now() - interval '3 days'; end $$;
set role anon;
do $$ begin assert public.rumo_ve(repeat('a1', 32), 0) = '[]'::jsonb; perform public.rumo_envia(repeat('b2', 32), array[encode(decode(repeat('cc', 60), 'hex'), 'base64')]); end $$;
reset role; do $$ begin assert (select count(*) from public.rumo_pontos) = 1, 'velhos'; end $$;
set role anon; select public.rumo_apaga(repeat('b2', 32)); reset role;
do $$ begin assert (select count(*) from public.rumo_pontos) = 0 and (select count(*) from public.rumo_rastros) = 0; end $$;
