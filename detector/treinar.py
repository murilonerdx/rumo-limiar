"""Treina e avalia o detector de REM do relógio.

Dados: Walch et al., sleep-accel 1.0.0, PhysioNet (ODC-By). 31 pessoas, relógio + polissonografia.
Uso: python treinar.py pasta   (pasta com hr/, lab/ e mov/ gerada por baixar.py)
Só usa o passado em cada instante, como no relógio. Avalia sempre em pessoas fora do treino.
"""
import sys, glob, os, json
import numpy as np
from sklearn.ensemble import HistGradientBoostingClassifier
from sklearn.metrics import roc_auc_score, average_precision_score
D=sys.argv[1]; EP=30
NOMES=['mov1','mov5','mov15','parado','fc_rel','fc_dp5','fc_dp15','fc_curta','horas']

def noite(i):
    lab=np.loadtxt(glob.glob(f'{D}/lab/{i}_*')[0]); hr=np.loadtxt(glob.glob(f'{D}/hr/{i}_*')[0],delimiter=','); mv=np.load(f'{D}/mov/{i}.npy')
    hr=hr[np.argsort(hr[:,0])]; n=len(lab); T=lab[:,0]
    # movimento por época: segundos com desvio do módulo > 0,02 g, ou giro do pulso
    s=np.full(n*EP,np.nan); k=mv[:,0].astype(int); ok=(k>=0)&(k<n*EP)
    g=mv[:,2:5]; gi=np.r_[0,np.linalg.norm(np.diff(g,axis=0),axis=1)]
    s[k[ok]]=((mv[ok,5]>.02)|(gi[ok]>.10)); at=np.nanmean(np.where(np.isnan(s),0,s).reshape(n,EP),axis=1); tem=(~np.isnan(s)).reshape(n,EP).mean(1)>.3
    fc=np.full(n,np.nan)
    for j,t in enumerate(T):
        v=hr[(hr[:,0]>t)&(hr[:,0]<=t+EP),1]
        if len(v): fc[j]=np.median(v)
    return T,lab[:,1],at,fc,tem

def feats(at,fc,inicio=0.):
    """Mesma conta que DetectorRem.kt."""
    F=[]; par=0; v=[]; ult=np.nan
    for j in range(len(at)):
        par=0 if at[j]>.03 else par+1
        if not np.isnan(fc[j]): ult=fc[j]
        v.append(ult)
        m=lambda q:float(np.mean(at[max(0,j-q+1):j+1]))
        a=np.array(v[-240:]); a=a[~np.isnan(a)]
        w=lambda q:np.array([x for x in v[-q:] if x==x])
        h=inicio+(j+1)*EP/3600
        if len(a)<10: f=[0,0,0,0]
        else:
            base=np.median(a); f=[(np.mean(w(4))-base)/5, np.std(w(10))/3, np.std(w(30))/3, (np.mean(w(4))-np.mean(w(30)))/5]
        F.append([np.sqrt(m(2)),np.sqrt(m(10)),np.sqrt(m(30)),min(par,40)/20]+[float(np.clip(x,-3,3)) for x in f]+[h/4])
    return np.floor(np.array(F)*1e5+.5)/1e5   # arredonda para dar o mesmo resultado no app

ids=sorted(os.path.basename(f).split('_')[0] for f in glob.glob(D+'/hr/*')); N={}
for i in ids:
    T,l,at,fc,tem=noite(i); val=(l>=0)&tem&(np.convolve(~np.isnan(fc),np.ones(10),'full')[:len(fc)]>0); N[i]=(feats(at,fc),l,val)
def suav(p,a=.25):
    o=[]; s=p[0]
    for q in p: s+=a*(q-s); o.append(s)
    return np.array(o)
def modelo(tr):
    A=np.vstack([N[i][0][N[i][2]] for i in tr]); y=np.concatenate([N[i][1][N[i][2]]==5 for i in tr])
    return HistGradientBoostingClassifier(max_iter=80,learning_rate=.06,max_leaf_nodes=8,min_samples_leaf=150,l2_regularization=5,early_stopping=False,random_state=1).fit(A,y)

def politica(p,at,h,inicio=4.,cedo=.40,tarde=.25):
    """Mesma regra de Maestro.kt: épocas em que o som toca."""
    pausa=0; o=np.zeros(len(p),bool)
    for j in range(len(p)):
        if at[j]>.10: pausa=4           # mexeu: espera 2 min
        elif pausa: pausa-=1
        o[j]= h[j]>=inicio and not pausa and p[j]>(cedo if h[j]<6 else tarde)
    return o
def resumo(nome,R):
    P=np.concatenate([r[1][r[3]] for r in R]); Y=np.concatenate([r[2][r[3]] for r in R]); H=np.concatenate([r[4][r[3]] for r in R]); S=H>=4
    print(f'{nome}: AUC {roc_auc_score(Y==5,P):.3f}, após 4 h {roc_auc_score(Y[S]==5,P[S]):.3f}')
    for n,f in (('  só horário, a partir de 6 h',lambda r:(r[4]>=6)),('  detector + horário',lambda r:politica(r[1],r[5],r[4]))):
        c=np.zeros(4); q=[]; m=[]
        for r in R:
            o=f(r)&r[3]; l=r[2][o]; c+=[(l==5).sum(),((l==1)|(l==2)).sum(),((l==3)|(l==4)).sum(),(l==0).sum()]; m.append((l==5).sum()/2)
            if o.sum(): q.append((l==5).mean())
        print(f'{n}: REM {c[0]/c.sum():.0%}, leve {c[1]/c.sum():.0%}, profundo {c[2]/c.sum():.0%}, acordado {c[3]/c.sum():.0%}; pessoa mediana {np.median(q):.0%} em REM; {np.median(m):.0f} min de som em REM; {sum(x>=5 for x in m)} de {len(R)} pessoas com 5 min ou mais')
B={i:noite(i) for i in ids}; M={i:modelo([k for k in ids if k!=i]) for i in ids}; rng=np.random.default_rng(1)
def rodada(perturba):
    R=[]
    for i in ids:
        T,l,at,fc,tem=B[i]; a,f=perturba(at.copy(),fc.copy()); F=feats(a,f); R.append((i,suav(M[i].predict_proba(F)[:,1]),l,N[i][2],F[:,8]*4,a))
    return R
resumo('Pessoas fora do treino',rodada(lambda a,f:(a,f)))
if '--rapido' not in sys.argv:
    resumo('Relógio 50% mais sensível a movimento',rodada(lambda a,f:(np.clip(a*1.5+.005,0,1),f)))
    resumo('Relógio menos sensível (metade)',rodada(lambda a,f:(a*.5,f)))
    resumo('Batimento com ruído de 2 bpm',rodada(lambda a,f:(a,f+rng.normal(0,2,len(f)))))
    resumo('Batimento mais suave (média de 1 min)',rodada(lambda a,f:(a,np.r_[f[:1],(f[1:]+f[:-1])/2])))
m=modelo(ids); arv=[]
for t in m._predictors: arv.append([[int(n['is_leaf']),int(n['feature_idx']),float(n['num_threshold']),int(n['left']),int(n['right']),float(n['value'])] for n in t[0].nodes])
base=float(np.ravel(m._baseline_prediction)[0])

# Exporta para o app: uma árvore por linha, nós "f,limiar,esq,dir" ou "=valor".
saida=os.path.join(os.path.dirname(os.path.abspath(__file__)),'modelo_rem.txt')
with open(saida,'w') as f:
    f.write(repr(base)+'\n')
    for t in arv: f.write(' '.join('=%r'%n[5] if n[0] else '%d,%r,%d,%d'%tuple(n[1:5]) for n in t)+'\n')
def bruto(x):
    s=base
    for t in arv:
        k=0
        while not t[k][0]: k=t[k][3] if x[t[k][1]]<=t[k][2] else t[k][4]
        s+=t[k][5]
    return 1/(1+np.exp(-s))
i=ids[0]; F=N[i][0]; print('exportação confere:',max(abs(bruto(x)-y) for x,y in zip(F,m.predict_proba(F)[:,1]))<1e-9)
# Noite de referência para o teste do app: atividade, batimento e probabilidade esperada.
with open(os.path.join(os.path.dirname(saida),'noite_teste.csv'),'w') as f:
    p=suav(m.predict_proba(F)[:,1])
    for a,b,c,l in zip(B[i][2],B[i][3],p,B[i][1]): f.write(f'{a!r},{"" if np.isnan(b) else repr(float(b))},{c:.9f},{int(l)}\n'.replace('np.float64(','').replace('),',','))
