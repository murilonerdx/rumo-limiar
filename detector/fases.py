"""Modelo das fases do sono para o resumo da manhã. Usa a noite inteira (passado e futuro).
Uso: python fases.py pasta   Exporta modelo_fases.txt e fases_teste.csv. Avalia em pessoas fora do treino."""
import sys, os, glob
import numpy as np
from concurrent.futures import ProcessPoolExecutor
from sklearn.ensemble import HistGradientBoostingClassifier
from sklearn.metrics import cohen_kappa_score, confusion_matrix
D=sys.argv[1]; EP=30; AQUI=os.path.dirname(os.path.abspath(__file__))
def noite(i):
    lab=np.loadtxt(glob.glob(f'{D}/lab/{i}_*')[0]); hr=np.loadtxt(glob.glob(f'{D}/hr/{i}_*')[0],delimiter=','); mv=np.load(f'{D}/mov/{i}.npy')
    n=len(lab); s=np.full(n*EP,np.nan); k=mv[:,0].astype(int); ok=(k>=0)&(k<n*EP); gi=np.r_[0,np.linalg.norm(np.diff(mv[:,2:5],axis=0),axis=1)]
    s[k[ok]]=((mv[ok,5]>.02)|(gi[ok]>.10)); at=np.nanmean(np.where(np.isnan(s),0,s).reshape(n,EP),axis=1); tem=(~np.isnan(s)).reshape(n,EP).mean(1)>.3
    fc=np.array([np.median(v) if len(v:=hr[(hr[:,0]>t)&(hr[:,0]<=t+EP),1]) else np.nan for t in lab[:,0]])
    return lab[:,1],at,fc,tem
def feats(at,fc):
    """Mesma conta que Fases.kt. Janelas centradas; batimento ausente repete o último."""
    n=len(at); f=fc.copy(); u=np.nan
    for j in range(n):
        if f[j]==f[j]: u=f[j]
        f[j]=u
    v=f[~np.isnan(f)]
    if not len(v): return None
    f=np.where(np.isnan(f),v[0],f); med=np.median(f); c=lambda x:float(np.clip(x,-3,3)); F=[]
    for j in range(n):
        w=lambda a,q:a[max(0,j-q):min(n,j+q+1)]
        F.append([at[j]]+[np.sqrt(np.mean(w(at,q))) for q in (1,5,15,40)]+[float(np.max(w(at,2)))]+[c((np.mean(w(f,2))-med)/5),c((np.mean(w(f,10))-med)/5),c((np.mean(w(f,2))-np.mean(w(f,30)))/5),c(np.std(w(f,5))/3),c(np.std(w(f,15))/3),c(np.std(w(f,40))/3),(j+1)/480,min(n-j,240)/240])
    return np.floor(np.array(F)*1e5+.5)/1e5
def suave(P,q=3): return np.array([P[max(0,j-q):j+q+1].mean(0) for j in range(len(P))])
C=np.array([0,1,1,2,2,3]); ids=sorted(os.path.basename(f).split('_')[0] for f in glob.glob(D+'/hr/*'))
N={}
for i in ids: l,a,f,t=noite(i); N[i]=(feats(a,f),l,(l>=0)&t,a,f)
def treina(tr):
    A=np.vstack([N[i][0][N[i][2]] for i in tr]); y=np.concatenate([C[N[i][1][N[i][2]].astype(int)] for i in tr])
    return HistGradientBoostingClassifier(max_iter=60,learning_rate=.08,max_leaf_nodes=8,min_samples_leaf=120,l2_regularization=5,early_stopping=False,random_state=1).fit(A,y)
def fora(i): return i,suave(treina([k for k in ids if k!=i]).predict_proba(N[i][0]))
if __name__=='__main__':
    os.environ['OMP_NUM_THREADS']='1'
    with ProcessPoolExecutor(4) as e: R=dict(e.map(fora,ids))
    y=np.concatenate([C[N[i][1][N[i][2]].astype(int)] for i in ids]); p=np.concatenate([R[i][N[i][2]].argmax(1) for i in ids]); M=confusion_matrix(y,p,normalize='true'); PR=confusion_matrix(y,p,normalize='pred')
    print(f'4 fases, pessoas fora do treino: acerto {np.mean(y==p):.0%}, kappa {cohen_kappa_score(y,p):.2f}')
    for k,n in enumerate(['acordado','leve','profundo','REM']): print(f'  {n}: encontra {M[k,k]:.0%} do que existe; quando diz, acerta {PR[k,k]:.0%}')
    er=[abs((R[i][N[i][2]].argmax(1)==3).sum()-(N[i][1][N[i][2]]==5).sum())/2 for i in ids]; print(f'  erro mediano no total de REM da noite: {np.median(er):.0f} min')
    # Despertares de 2 min ou mais: quantos são encontrados, com folga de 2 min
    ac=ex=certo=dito=0
    for i in ids:
        l=(N[i][1]==0); q=R[i].argmax(1)==0
        def blocos(z,m):
            o=[];s=None
            for j,b in enumerate(list(z)+[False]):
                if b and s is None: s=j
                if not b and s is not None:
                    if j-s>=m: o.append((s,j))
                    s=None
            return o
        for a,b in blocos(l,4): ex+=1; ac+=q[max(0,a-4):b+4].any()
        for a,b in blocos(q,2): dito+=1; certo+=l[max(0,a-4):b+4].any()
    print(f'  despertares de 2 min ou mais: encontra {ac} de {ex}; dos {dito} que aponta, {certo} são reais')
    m=treina(ids); G=len(m._predictors[0]); b=np.ravel(m._baseline_prediction)
    with open(AQUI+'/modelo_fases.txt','w') as f:
        f.write(' '.join(repr(float(x)) for x in b)+'\n')
        for it in m._predictors:
            for t in it: f.write(' '.join('=%.6g'%n['value'] if n['is_leaf'] else '%d,%r,%d,%d'%(n['feature_idx'],float(n['num_threshold']),n['left'],n['right']) for n in t.nodes)+'\n')
    i=ids[0]; q=suave(m.predict_proba(N[i][0]))
    with open(AQUI+'/fases_teste.csv','w') as f:
        for a,h,r,l in zip(N[i][3],N[i][4],q,N[i][1]): f.write(f'{float(a)!r},{"" if h!=h else float(h)!r},'+','.join('%.7f'%x for x in r)+f',{int(l)}\n')
