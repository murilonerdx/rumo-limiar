"""O horário do REM de uma pessoa se repete? Mede em Sleep-EDF (duas noites seguidas por pessoa).
Compara, na noite 2, o padrão médio das outras pessoas com o padrão ajustado pela noite 1.
Uso: python pessoal.py pasta_com_hipnogramas"""
import sys,glob,os,re
import numpy as np
P=sys.argv[1]; B=20 # faixas de 10 min
def ler(f):
    b=open(f,'rb').read(); h=int(b[184:192]); s=b[h:].decode('latin1'); e=[]
    for m in re.finditer(r'\+(\d+(?:\.\d+)?)\x15(\d+(?:\.\d+)?)\x14Sleep stage (.)\x14',s): e.append((float(m[1]),float(m[2]),m[3]))
    fim=int(max(a+d for a,d,_ in e)/30); v=np.full(fim,-1)
    for a,d,k in e: v[int(a/30):int((a+d)/30)]={'W':0,'1':1,'2':2,'3':3,'4':3,'R':5}.get(k,-1)
    # Início do sono: primeira época de N2 ou mais fundo com 10 min quase só de sono depois.
    for i in range(len(v)-20):
        if v[i] in (2,3,5) and (v[i:i+20]>0).mean()>.8: break
    d=np.where(v>0)[0]; g=np.where(np.diff(d)>120)[0]; u=[x for x in g if d[x]>i+360]
    return v[i:(d[u[0]] if u else d[-1])+1]
N={}
for f in sorted(glob.glob(P+'/SC4*Hypnogram.edf')): N.setdefault(os.path.basename(f)[3:5],[]).append(ler(f))
N={k:v for k,v in N.items() if len(v)==2 and all(len(x)>600 and (x==5).sum()>=20 for x in v)}; ids=list(N); print(len(ids),'pessoas com duas noites de mais de 5 h e 10 min ou mais de REM')
lat=np.array([[np.argmax(x==5)/2 for x in N[i]] for i in ids]); r=lambda a,b:np.corrcoef(a.argsort().argsort(),b.argsort().argsort())[0,1]
def ciclos(x): # começos de períodos de REM separados por 20 min ou mais
    e=np.where(x==5)[0]; ini=[e[0]]+[b for a,b in zip(e,e[1:]) if b-a>40]; return np.median(np.diff(ini))/2 if len(ini)>2 else np.nan
cic=np.array([[ciclos(x) for x in N[i]] for i in ids]); ok=~np.isnan(cic).any(1); tot=np.array([[(x==5).mean() for x in N[i]] for i in ids])
print(f'Primeiro REM: mediana {np.median(lat):.0f} min; faixa de 80% {np.percentile(lat,10):.0f} a {np.percentile(lat,90):.0f}; repetição entre noites (Spearman) {r(*lat.T):.2f}; diferença mediana {np.median(abs(lat[:,0]-lat[:,1])):.0f} min')
print(f'Ciclo: mediana {np.nanmedian(cic):.0f} min; repetição {r(*cic[ok].T):.2f}; diferença mediana {np.median(abs(cic[ok,0]-cic[ok,1])):.0f} min'); print(f'Fração de REM: repetição {r(*tot.T):.2f}')
T=54 # 9 h em faixas de 10 min
def conta(x):
    a=np.zeros(T);n=np.zeros(T); v=x>=0; k=np.minimum(np.arange(len(x))//B,T-1); np.add.at(n,k[v],1); np.add.at(a,k[v],(x[v]==5)); return a,n
def liso(a,s):
    if not s: return a
    q=np.arange(-9,10); w=np.exp(-q*q/(2*s*s)); return np.convolve(np.pad(a,9,'edge'),w/w.sum(),'valid')
C={i:[conta(x) for x in N[i]] for i in ids}; rng=np.random.default_rng(0)
def auc(p,y): o=np.argsort(np.argsort(p+rng.random(len(p))*1e-9)); n=y.sum(); return (o[y].sum()-n*(n-1)/2)/(n*(~y).sum())
def avalia(k,s,ruido=0,de=0):
    L=[];A=[]
    for i in ids:
        for t in (0,1):
            x=N[i][t]; ya=N[i][1-t].copy()
            if ruido: # erros do resumo do app: 55% do REM achado, 68% de precisão, em blocos de 5 min
                m=np.repeat(rng.random(len(ya)//10+1),10)[:len(ya)]; rem=ya==5; f=.55*rem.sum()*(1-.68)/.68/max(1,(~rem).sum()); ya=np.where(rem,np.where(m<.55,5,2),np.where(m<f,5,np.where(rem,2,2)))
            a=sum(C[j][q][0] for j in ids if j!=i for q in (0,1)); n=sum(C[j][q][1] for j in ids if j!=i for q in (0,1)); pop=liso(a,1)/np.maximum(liso(n,1),1)
            pa,pn=conta(ya); p=(k*B*pop+liso(pa,s))/(k*B+liso(pn,s)) if k else pop
            v=x>=0; q=np.clip(p[np.minimum(np.arange(len(x))//B,T-1)],.005,.98); v&=np.arange(len(x))>=de; y=(x==5)[v]; q=q[v]
            if y.sum()<5 or (~y).sum()<5: continue
            L.append(-np.mean(np.where(y,np.log(q),np.log(1-q)))); A.append(auc(q,y))
    return np.mean(L),np.mean(A)
print('\nPrever o REM da outra noite só pelo horário (perda menor é melhor; AUC maior é melhor)')
for nome,de in (('noite toda',0),('depois de 4 h',480)):
    b=avalia(0,0,0,de); print(f'  {nome}: padrão médio: perda {b[0]:.4f}, AUC {b[1]:.3f}')
    for k in (3,8,20,50):
        for s in (1.5,3): e=avalia(k,s,0,de); f=avalia(k,s,1,de); print(f'    peso médio {k:2}, suavização {s}: perda {e[0]:.4f} ({e[0]-b[0]:+.4f}), AUC {e[1]:.3f} | com o erro do app: {f[0]-b[0]:+.4f}, AUC {f[1]:.3f}')
print('\nPrever a hora do REM (erro mediano, em minutos, na outra noite)')
def inicios(x):
    e=np.where(x==5)[0]; return np.array([e[0]]+[b for a,b in zip(e,e[1:]) if b-a>40])/2
I={i:[inicios(x) for x in N[i]] for i in ids}
for k in (0,.5,1,2,4): # peso do padrão médio, em noites; 0 = só a outra noite da pessoa; None = só o médio
    pr=[];md=[];cp=[];cm=[]
    for i in ids:
        o=[j for j in ids if j!=i]; mp=np.median(np.concatenate([[I[j][q][0] for q in (0,1)] for j in o])); mc=np.median(np.concatenate([np.diff(I[j][q]) for j in o for q in (0,1)]))
        for t in (0,1):
            a=I[i][1-t]; b=I[i][t]; md.append(abs(b[0]-mp)); pr.append(abs(b[0]-(k*mp+a[0])/(k+1)))
            d=np.diff(a); c=(k*mc*3+d.sum())/(k*3+len(d)) if k*3+len(d) else mc
            for u in np.diff(b): cm.append(abs(u-mc)); cp.append(abs(u-c))
    print(f'  peso {k}: primeiro REM: médio {np.median(md):.0f}, pessoal {np.median(pr):.0f} (média {np.mean(md):.0f} e {np.mean(pr):.0f}) | próximo ciclo: médio {np.median(cm):.0f}, pessoal {np.median(cp):.0f} (média {np.mean(cm):.1f} e {np.mean(cp):.1f})')
