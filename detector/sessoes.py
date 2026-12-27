"""Mede duas regras do app: a hora de acordar na madrugada e o detector num cochilo.
Uso: python sessoes.py pasta

Dados: Walch et al., sleep-accel 1.0.0, PhysioNet (ODC-By). 31 pessoas, relógio + polissonografia.
Uso: python treinar.py pasta   (pasta com hr/, lab/ e mov/ gerada por baixar.py)
Só usa o passado em cada instante, como no relógio. Avalia sempre em pessoas fora do treino.
"""
import sys, glob, os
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

def acorda(p,at,ini,fim):
    """Mesma regra de Despertador em Maestro.kt. Devolve (época, motivo)."""
    forte=[]
    for j in range(len(p)):
        forte.append(p[j]>.40); rem=sum(forte[-24:])>=10
        if j<ini: continue
        if j>=fim: return j,'limite'
        if rem and (at[j]>.10 or max(p[j-1:j+1])<.40): return j,'fim do REM'
    return None,None
if __name__=='__main__':
    B={i:noite(i) for i in ids}; M={i:modelo([k for k in ids if k!=i]) for i in ids}; P={i:suav(M[i].predict_proba(N[i][0])[:,1]) for i in ids}
    saiu=lambda l,j:(l[max(0,j-10):j+1]==5).sum()>=4        # 2 min ou mais de REM nos últimos 5 min
    print('Madrugada: acordou logo depois de REM real (2 min ou mais nos últimos 5 min)')
    for h0,h1 in ((4.5,5.75),(5,6.25),(5.5,6.75),(6,7.25)):
        a=b=n=pr=0; fixo=0; mot={}; prof=0
        for i in ids:
            l=B[i][1]; j,m=acorda(P[i],B[i][2],int(h0*120),int(h1*120))
            if len(l)<int(h1*120)+1: continue
            n+=1; a+=saiu(l,j); mot[m]=mot.get(m,0)+1; prof+=l[j] in (3,4); fixo+=saiu(l,int(h0*120))
        print(f'  janela {h0} a {h1} h: relógio {a} de {n}; hora fixa {fixo} de {n}; motivos {mot}; em sono profundo {prof}')
    print('Cochilo simulado: 90 min do fim da noite, detector começando do zero')
    for ini in (5,5.5,6):
        for off in (0,5,6,6.5):
            pp=[];yy=[];tq=0;tr=0
            for i in ids:
                T,l,at,fc,tem=B[i]; s=int(ini*120); e=s+180
                if len(l)<e: continue
                q=suav(M[i].predict_proba(feats(at[s:e],fc[s:e],off))[:,1]); v=(l[s:e]>=0); v[:20]=False
                pp.append(q[v]); yy.append(l[s:e][v]==5); o=(q>.40)&v; tq+=o.sum(); tr+=(o&(l[s:e]==5)).sum()
            pp=np.concatenate(pp); yy=np.concatenate(yy); print(f'  a partir de {ini} h, relógio interno em {off} h: AUC {roc_auc_score(yy,pp):.2f}; REM existente {yy.mean():.0%}; sinais acima de 0,40: {tq/2:.0f} min, {tr/max(1,tq):.0%} em REM')
