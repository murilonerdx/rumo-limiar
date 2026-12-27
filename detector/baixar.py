"""Baixa os dados do sleep-accel (PhysioNet, ODC-By) e reduz a aceleração a 1 linha por segundo.
Uso: python baixar.py pasta     (cerca de 2,2 GB lidos, 60 MB gravados)"""
import sys, os, hashlib, urllib.request
from concurrent.futures import ProcessPoolExecutor
import numpy as np
B='https://physionet.org/files/sleep-accel/1.0.0/'
def pega(f,destino,soma):
    for _ in range(4):
        b=urllib.request.urlopen(B+f,timeout=120).read()
        if hashlib.sha256(b).hexdigest()==soma: open(destino,'wb').write(b); return
    raise RuntimeError('arquivo com erro: '+f)
def mov(a):
    i,d=a; s={}
    for l in urllib.request.urlopen(f'{B}motion/{i}_acceleration.txt',timeout=120):
        q=l.split()
        if len(q)!=4: continue
        t=float(q[0])
        if t<-1800 or t>43200: continue
        x,y,z=map(float,q[1:]); m=(x*x+y*y+z*z)**.5; v=s.setdefault(int(t//1),[0]*6)
        for k,u in enumerate((1,x,y,z,m,m*m)): v[k]+=u
    np.save(f'{d}/mov/{i}.npy',np.array([[k,v[0],v[1]/v[0],v[2]/v[0],v[3]/v[0],max(0,v[5]/v[0]-(v[4]/v[0])**2)**.5] for k,v in sorted(s.items())])); return i
if __name__=='__main__':
    d=sys.argv[1]; [os.makedirs(f'{d}/{x}',exist_ok=True) for x in ('hr','lab','mov')]; ids=[]
    for l in urllib.request.urlopen(B+'SHA256SUMS.txt').read().decode().splitlines():
        soma,f=l.split()
        if f.startswith('heart_rate/'): pega(f,f'{d}/hr/'+f.split('/')[1],soma); ids.append(f.split('/')[1].split('_')[0])
        if f.startswith('labels/'): pega(f,f'{d}/lab/'+f.split('/')[1],soma)
    with ProcessPoolExecutor(4) as e:
        for i in e.map(mov,[(i,d) for i in ids]): print('ok',i,flush=True)
