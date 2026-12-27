"""O detector melhora se souber quanto tempo passou desde o último REM que ele mesmo apontou? Uso: python ciclo.py pasta"""
import os,sys
s=open(os.path.join(os.path.dirname(os.path.abspath(__file__)),'treinar.py')).read(); exec(s[:s.index('def resumo(nome,R)')])
from sklearn.ensemble import HistGradientBoostingClassifier as G
from sklearn.model_selection import GroupKFold
B={i:noite(i) for i in ids}
def extra(p): # tudo causal, a partir da própria saída
    r=np.zeros((len(p),5)); fim=-1; dentro=0; ac=0; ini=-1
    for j in range(len(p)):
        f=p[j]>.40
        if f: 
            if dentro==0 and (fim<0 or j-fim>40): ini=j
            dentro+=1; ac+=1; fim=j
        else: dentro=0
        r[j]=[(j-fim)/120 if fim>=0 else 4,(j-ini)/120 if ini>=0 else 4,min(dentro,80)/40,ac/120,max(p[max(0,j-10):j+1])]
    return r
# Validação dupla: as saídas usadas no segundo estágio vêm sempre de modelos que não viram a pessoa.
gk=np.arange(len(ids))%6; R1=[];R2=[];Y=[];H=[]
from concurrent.futures import ThreadPoolExecutor
def dobra(g):
    tr=[i for i,k in zip(ids,gk) if k!=g]; te=[i for i,k in zip(ids,gk) if k==g]; sub=np.arange(len(tr))%5; F=[];L=[]
    for q in range(5):
        m=modelo([i for i,k in zip(tr,sub) if k!=q])
        for i in [i for i,k in zip(tr,sub) if k==q]: p=suav(m.predict_proba(N[i][0])[:,1]); l=B[i][1]; v=l>=0; F.append(np.c_[p,extra(p),N[i][0][:,8]][v]); L.append((l==5)[v])
    m2=G(max_iter=60,max_leaf_nodes=6,learning_rate=.07,min_samples_leaf=150,l2_regularization=5).fit(np.concatenate(F),np.concatenate(L)); m=modelo(tr); out=[]
    for i in te: p=suav(m.predict_proba(N[i][0])[:,1]); q=m2.predict_proba(np.c_[p,extra(p),N[i][0][:,8]])[:,1]; out.append((i,p,q,B[i][1]))
    return out
O=[o for g in range(6) for o in dobra(g)]
for h in (0,4):
    a=[];b=[];pa=[];pb=[]
    P,Q,Z=[np.concatenate([x[k][int(h*120):][x[3][int(h*120):]>=0] for x in O]) for k in (1,2,3)]; y=Z==5
    n=int((P>.40).sum()); c=np.sort(Q)[-n]
    ind=[(roc_auc_score(z==5,p),roc_auc_score(z==5,q)) for _,p,q,z in ((x[0],x[1][int(h*120):][x[3][int(h*120):]>=0],x[2][int(h*120):][x[3][int(h*120):]>=0],x[3][int(h*120):][x[3][int(h*120):]>=0]) for x in O) if 5<(z==5).sum()<len(z)-5]
    ind=np.array(ind); print(f'depois de {h} h: AUC {roc_auc_score(y,P):.3f} -> {roc_auc_score(y,Q):.3f}; por pessoa {ind[:,0].mean():.3f} -> {ind[:,1].mean():.3f} (melhora em {(ind[:,1]>ind[:,0]).sum()} de {len(ind)}); sinais em REM, mesma quantidade: {y[P>.40].mean():.1%} -> {y[Q>=c].mean():.1%}')
