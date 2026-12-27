const {chromium}=require('playwright'),path=require('path');
exports.abrir=async(opt={})=>{ const b=await chromium.launch({args:['--autoplay-policy=no-user-gesture-required']}); const c=await b.newContext({viewport:{width:390,height:844},acceptDownloads:true,...opt}); const p=await c.newPage(); const erros=[]; p.on('pageerror',e=>erros.push(e.message)); p.on('console',m=>m.type()==='error'&&erros.push(m.text()));
  await p.addInitScript(()=>{window.__LIMIAR_TESTE=true;}); await p.goto('file://'+path.resolve(__dirname,'../index.html')); return {b,c,p,erros}; };
exports.liberar=p=>p.evaluate(()=>{ db.triagem={saude:'nao'}; if($('triagem').open) $('triagem').close(); salvar(); pintarNoite(); });
let falhas=0; exports.ok=(n,v,x='')=>{ console.log((v?'ok    ':'FALHA ')+n,x); if(!v) falhas++; }; exports.fim=()=>process.exitCode=falhas?1:0;
