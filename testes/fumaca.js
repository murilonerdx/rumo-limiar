// Fumaça visual: node testes/fumaca.js <pasta-de-saida>
const {chromium}=require('playwright'),path=require('path'),fs=require('fs');
(async()=>{
  const out=process.argv[2]||'/tmp/limiar'; fs.mkdirSync(out,{recursive:true});
  const b=await chromium.launch({args:['--autoplay-policy=no-user-gesture-required']});
  const p=await b.newPage({viewport:{width:390,height:844}}); const erros=[];
  p.on('pageerror',e=>erros.push(e.message)); p.on('console',m=>m.type()==='error'&&erros.push(m.text()));
  await p.addInitScript(()=>{window.__LIMIAR_TESTE=true;});
  await p.goto('file://'+path.resolve(__dirname,'../index.html'));
  await p.screenshot({path:out+'/00-triagem.png'});
  await p.click('text=Não >> nth=0').catch(()=>{}); await p.evaluate(()=>{ db.triagem={saude:'nao'}; $('triagem').close(); db.cfg.intencao='perceber que estou sonhando'; db.cfg.sinal='casa antiga'; $('intencao').value=db.cfg.intencao; $('sinal').value=db.cfg.sinal; salvar(); pintarNoite(); });
  await p.waitForTimeout(500); await p.screenshot({path:out+'/01-noite.png'});
  await p.evaluate(()=>{ iniciarSessao(); clearInterval(S.timer); S.pausa=false; });
  for(const t of [4,14,75,124,132,146,158,190,200,260,290,310,340,365,390,425,446,470,490,510,530,690,760,820,875,930,1010,1045,1070]){
    await p.evaluate(t=>{ window.requestAnimationFrame=()=>0; desenharQuadro(quadro(S.rot,S.cfg,t),S); },t);
    await p.screenshot({path:`${out}/s-${String(t).padStart(4,'0')}.png`});
  }
  console.log(erros.length?erros:'sem erros'); await b.close();
})();
