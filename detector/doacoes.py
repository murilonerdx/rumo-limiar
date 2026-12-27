"""Usa as noites enviadas pelo app para medir o detector e ver se um novo, treinado também com elas, acerta mais.
1. No Supabase, SQL Editor: select encode(doador,'hex') doador, noite, dado from limiar_doacoes;  e exporte em CSV ou JSON.
2. python doacoes.py noites.csv pasta_do_sleep_accel
As fases vêm do Samsung Health, que também erra. O novo só vale a pena se ganhar em pessoas que ele nunca viu.
Não troca o modelo do app: só mostra os números. Guarde o arquivo exportado fora do repositório."""
import sys,os,csv,json
arq,pasta=sys.argv[1],sys.argv[2]; csv.field_size_limit(10**8); aqui=os.path.dirname(os.path.abspath(__file__))
sys.argv=['treinar.py',pasta]; s=open(os.path.join(aqui,'treinar.py')).read(); exec(s[:s.index('def resumo(nome,R)')])
lin=json.load(open(arq)) if arq.endswith('.json') else list(csv.DictReader(open(arq,newline='')))
G=[]
for r in lin:
    d=r['dado'] if isinstance(r['dado'],dict) else json.loads(r['dado']); n=len(d['at']); num=lambda v:np.array([np.nan if x is None else float(x) for x in v])
    at,fc,rem=num(d['at']),num(d['fc']),num(d['rem']); y=np.full(n,-1)
    for a,b,f in d['fases']: y[int(np.ceil(a-.5)):int(np.ceil(b-.5))]=int(f)==3 # vale a fase do meio da época
    ok=(y>=0)&~np.isnan(at)&~np.isnan(rem)&(np.convolve(~np.isnan(fc),np.ones(10),'full')[:n]>0)
    if ok.sum()>=240 and 10<=(y[ok]==1).sum()<ok.sum(): G.append((r['doador'],feats(np.nan_to_num(at),fc),y,ok,rem))
P=sorted({g[0] for g in G}); print(f'{len(lin)} noites recebidas, {len(G)} aproveitadas, {len(P)} pessoas')
if not G: sys.exit()
def mede(nome,S):
    a=[]; c=t=0
    for q in P: # cada pessoa pesa igual
        z=[(p[g[3]],g[2][g[3]]) for p,g in zip(S,G) if g[0]==q]; p,y=np.concatenate([x[0] for x in z]),np.concatenate([x[1] for x in z]); a.append(roc_auc_score(y,p)); o=p>.40; c+=y[o].sum(); t+=o.sum()
    print(f'{nome}: AUC média por pessoa {np.mean(a):.3f}; sinais em REM {c/max(t,1):.0%}'); return np.array(a)
velho=mede('detector do app',[g[4] for g in G])
if len(P)<10: print('Menos de 10 pessoas: ainda não dá para treinar e comparar com segurança.'); sys.exit()
XA=np.vstack([N[i][0][N[i][2]] for i in ids]); YA=np.concatenate([N[i][1][N[i][2]]==5 for i in ids]); novo=[None]*len(G); dobra={q:k%5 for k,q in enumerate(np.random.default_rng(0).permutation(P))}
for k in range(5): # a pessoa avaliada nunca está no treino
    tr=[g for g in G if dobra[g[0]]!=k]; m=HistGradientBoostingClassifier(max_iter=80,learning_rate=.06,max_leaf_nodes=8,min_samples_leaf=150,l2_regularization=5,early_stopping=False,random_state=1).fit(np.vstack([XA]+[g[1][g[3]] for g in tr]),np.concatenate([YA]+[g[2][g[3]]==1 for g in tr]))
    for i,g in enumerate(G):
        if dobra[g[0]]==k: novo[i]=suav(m.predict_proba(g[1])[:,1])
dif=mede('treinado também com as noites enviadas',novo)-velho; b=np.random.default_rng(1).choice(dif,(4000,len(dif))).mean(1); lo,hi=np.percentile(b,[2.5,97.5])
print(f'Ganho por pessoa: {dif.mean():+.3f} (faixa de 95%: {lo:+.3f} a {hi:+.3f}). '+('Vale trocar o modelo.' if lo>0 else 'Ainda não há ganho claro: mantenha o modelo do app.'))
