// Mede os sons em OfflineAudioContext.
const {abrir,liberar,ok,fim}=require('./comum');
(async()=>{ const {b,p,erros}=await abrir(); await liberar(p);
  const r=await p.evaluate(async()=>{ const sr=44100, R={}; const pico=d=>d.reduce((a,x)=>Math.max(a,Math.abs(x)),0), rms=(d,a,z)=>{ let s=0; for(let i=a*sr|0;i<(z*sr|0);i++) s+=d[i]*d[i]; return Math.sqrt(s/((z-a)*sr)); };
    const goertzel=(d,f,a,z)=>{ let re=0,im=0; for(let i=a*sr|0;i<(z*sr|0);i++){ re+=d[i]*Math.cos(2*Math.PI*f*i/sr); im+=d[i]*Math.sin(2*Math.PI*f*i/sr); } return Math.hypot(re,im)*2/((z-a)*sr); };
    { const c=new OfflineAudioContext(1,sr*2,sr); tocarSinal(c,c.destination,.5,.2); const d=(await c.startRendering()).getChannelData(0); let i=0,j=d.length-1; while(Math.abs(d[i])<1e-5)i++; while(Math.abs(d[j])<1e-5)j--; let salto=0; for(let k=1;k<d.length;k++) salto=Math.max(salto,Math.abs(d[k]-d[k-1]));
      R.sinal={ms:(j-i)/sr*1000,ini:i/sr,pico:pico(d),salto,notas:[[.5,.68],[.71,.88],[.91,1.13]].map(([a,z])=>[400,600,800].map(f=>goertzel(d,f,a,z)))}; }
    const mix=async(cena,o={})=>{ const c=new OfflineAudioContext(2,sr*12,sr), m=new Mesa(c,visualDe(7)); m.ajustar({cena,a:.5,p:.5},{bin:!!o.bin},o.t||300,o.v??.5,0); if(o.fim) m.geral.gain.setTargetAtTime(0,8,.02); const b=await c.startRendering(); return [b.getChannelData(0),b.getChannelData(1)]; };
    R.mix={}; const cs=['respiro','tattva','vazio','escada','sois','agua','porta','texto','ssild','pontos','elevador','tunel','externa','lotus']; const xs=await Promise.all(cs.map(c=>mix(c,{t:c==='pontos'||c==='tunel'||c==='elevador'?760:300,v:1}))); cs.forEach((c,i)=>R.mix[c]=[pico(xs[i][0]),rms(xs[i][0],8,12)]);
    const [L,D]=await mix('ssild',{bin:true}); R.bin=[goertzel(L,200,6,11),goertzel(L,205,6,11),goertzel(D,200,6,11),goertzel(D,205,6,11)];
    const f=await mix('lotus',{fim:true}); R.fim=pico(f[0].subarray(sr*9)); return R; });
  const n=r.sinal; ok('sinal dura 650 ms',Math.abs(n.ms-650)<8,n.ms.toFixed(1)); ok('400, 600 e 800 Hz em ordem',n.notas.every((x,i)=>x[i]>4*Math.max(...x.filter((_,j)=>j!==i))),JSON.stringify(n.notas.map(x=>x.map(y=>+y.toFixed(3))))); ok('sinal baixo e sem estalo',n.pico<=.21&&n.salto<.03,[n.pico.toFixed(3),n.salto.toFixed(4)]);
  for(const [c,[pk,rm]] of Object.entries(r.mix)) ok('fundo '+c,pk<.6&&rm>1e-4,`pico ${pk.toFixed(3)} rms ${rm.toFixed(4)}`); ok('elevador é o mais silencioso da subida',r.mix.elevador[1]<r.mix.pontos[1]*.5&&r.mix.elevador[1]<r.mix.tunel[1]*.5);
  ok('binaural: 200 Hz à esquerda, 205 à direita',r.bin[0]>5*r.bin[1]&&r.bin[3]>5*r.bin[2],r.bin.map(x=>x.toFixed(4)).join(' ')); ok('som encerra em silêncio',r.fim<1e-5,r.fim); ok('sem erros',!erros.length,erros.join('|')); await b.close(); fim(); })().catch(e=>{console.error(e);process.exit(1)});
