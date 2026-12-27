"""Simula o teste pessoal: noites sorteadas em blocos de 4, olhadas a cada noite.
Taxas por semana vindas do estudo do app de Konkoly e colegas (2024): 0,74 antes e 2,11 com o som.
Uso: python poder.py"""
import numpy as np
r=np.random.default_rng(1); S=1500; MAX=60; D=3000
def melhor(la,na,lb,nb): # chance de a taxa A ser maior, com prior Gama(0,5; 3)
    return r.gamma(.5+la,1/(3+na),(D,len(la))).__gt__(r.gamma(.5+lb,1/(3+nb),(D,len(lb)))).mean(0)
for nome,a,b in (('iguais (0,74)',.74,.74),('iguais (2,11)',2.11,2.11),('estudo (0,74 x 2,11)',2.11,.74),('grande (0,74 x 4)',4,.74)):
    A=r.poisson(a/7,(S,MAX)).cumsum(1); B=r.poisson(b/7,(S,MAX)).cumsum(1)
    P={n:melhor(A[:,n-1],n,B[:,n-1],n) for n in range(8,MAX+1,2)}
    for lim in (.95,.975,.99):
        fim=np.full(S,0); certo=np.zeros(S,bool)
        for n,p in P.items():
            q=(fim==0)&((p>lim)|(p<1-lim)); fim[q]=n; certo[q]=p[q]>.5
        t=lambda n:((fim>0)&(fim<=n))
        print(f'{nome:22} limite {lim}: decide A em até 14/30/60 noites por lado: '+' '.join(f'{(t(n)&certo).mean():.0%}' for n in (14,30,60))+f'; decide B: {((fim>0)&~certo).mean():.0%}')
