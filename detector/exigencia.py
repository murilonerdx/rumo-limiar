"""Exigência pessoal sem rótulo: a pessoa sempre recebe sinal nos N% de épocas com maior chance de REM dela.
O corte vem de metade das épocas da noite (blocos alternados de 20 min) e é medido na outra metade. Uso: python exigencia.py pasta"""
import os
s=open(os.path.join(os.path.dirname(os.path.abspath(__file__)),'treinar.py')).read(); exec(s[:s.index('def rodada(perturba)')])
P={i:suav(M[i].predict_proba(N[i][0])[:,1]) for i in ids}
D4={}
for i in ids:
    l=B[i][1]; j=np.arange(len(l)); u=(j>=480)&(l>=0)
    if u.sum()>=120: D4[i]=(P[i][u],l[u]==5,(j[u]//40)%2)
print(len(D4),'pessoas com 1 h ou mais de sono depois de 4 h')
pop=np.concatenate([p for p,_,_ in D4.values()])
def mede(nome,corte):
    q=[];m=[];t=0;c=0;R=[]
    for i,(p,y,b) in D4.items():
        for k in (0,1):
            z=b==k; o=p[z]>corte(i,p[~z]); t+=o.sum(); c+=(o&y[z]).sum()
        o=np.concatenate([p[b==k]>corte(i,p[b!=k]) for k in (0,1)]); yy=np.concatenate([y[b==k] for k in (0,1)])
        m.append((o&yy).sum()/2); R.append((o&yy).sum()/max(1,yy.sum()))
        if o.sum(): q.append(yy[o].mean())
    m=np.array(m); print(f'{nome:34} {t/2/len(D4):4.0f} min por noite; em REM {c/t:.0%} (pessoa mediana {np.median(q):.0%}); REM coberto {np.mean(R):.0%}; pessoas com menos de 5 min em REM: {(m<5).sum()}; menor quarto {np.percentile(m,25):.0f} min')
mede('fixa .40',lambda i,p:.40); mede('fixa .25',lambda i,p:.25)
for f in (.25,.30,.35,.40,.50):
    c0=np.quantile(pop,1-f); mede(f'fixa, mesmos {f:.0%}',lambda i,p:c0); mede(f'pessoal, {f:.0%}',lambda i,p:np.quantile(p,1-f))
    mede(f'meio a meio, {f:.0%}',lambda i,p:(np.quantile(p,1-f)+c0)/2)
print('Fração de épocas depois de 4 h acima de cada corte: '+', '.join(f'{c}: {(pop>c).mean():.0%}' for c in (.28,.40,.55)))
