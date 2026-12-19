const cv=document.getElementById("c"),g=cv.getContext("2d");
const T=32,W=608,H=352,ROWS=11,GR=0.5;
const TH=[
{n:"Matmata",s:["#ff9f68","#ffe0a3"],gr:"#c9803f",tp:"#ecaa5c",dk:"#8a5126",f:"#e8a066",nr:"#d58a4a"},
{n:"Désert",s:["#4fb8ee","#fff0b8"],gr:"#e2b04e",tp:"#f8dc80",dk:"#a87a25",f:"#f2cc70",nr:"#e8b653"},
{n:"Lacs de sel",s:["#7fd3cf","#ffe8f0"],gr:"#dfe8ea",tp:"#ffffff",dk:"#97b2bb",f:"#c3e6e4",nr:"#a8d4d9"},
{n:"Forteresse",s:["#241338","#74315f"],gr:"#4a3a55",tp:"#7a6590",dk:"#241a2e",f:"#3b2752",nr:"#2d1c40"}];
const BN={5:"Scorpion géant",10:"Sorcière du sel",15:"Sorcière du sel",20:"Empereur maléfique"};
let ep=1,unl=1,state="title",grid,cols,ents,coinsL,parts,p,cam=0,lockX=0,lockOn=false,hearts=3,coinsN=0,score=0,flag,isBoss,bossE,len,gnd,t=0,th=TH[0],shake=0;
try{unl=+localStorage.getItem("zario_u")||1}catch(e){}
const keys={l:0,r:0,j:0};
function rng(a){return function(){a|=0;a=a+0x6D2B79F5|0;let x=Math.imul(a^a>>>15,1|a);x=x+Math.imul(x^x>>>7,61|x)^x;return((x^x>>>14)>>>0)/4294967296}}
let AC;function beep(f,d,ty,v){try{AC=AC||new (window.AudioContext||window.webkitAudioContext)();const o=AC.createOscillator(),gn=AC.createGain();o.type=ty||"square";o.frequency.value=f;gn.gain.value=v||.05;gn.gain.exponentialRampToValueAtTime(.001,AC.currentTime+d);o.connect(gn);gn.connect(AC.destination);o.start();o.stop(AC.currentTime+d)}catch(e){}}
function build(){
 const rnd=rng(ep*7919+3);th=TH[Math.floor((ep-1)/5)];
 isBoss=ep%5===0;len=isBoss?70+ep:100+ep*4;cols=len+(isBoss?24:8);
 grid=Array.from({length:ROWS},()=>new Uint8Array(cols));ents=[];coinsL=[];parts=[];bossE=null;
 gnd=new Array(cols).fill(false);let c=0,last=-9;
 while(c<cols){
  if(c>=10&&c<len-3&&c-last>=6&&rnd()<.1+ep*.004){const gw=2+(rnd()<.45?1:0);
   for(let i=0;i<gw;i++)coinsL.push({x:(c+i)*T+10,y:7*T+(i==1?-8:0)+4,got:0});c+=gw;last=c;continue}
  gnd[c]=true;grid[9][c]=1;grid[10][c]=1;c++}
 for(c=12;c<len-4;c++){
  if(!gnd[c]||!gnd[c+1]||!gnd[c-1])continue;const r=rnd();
  if(r<.05){const n=3+(rnd()*3|0);for(let i=0;i<n&&c+i<len-4;i++){grid[6][c+i]=(i%2&&rnd()<.6)?3:2;coinsL.push({x:(c+i)*T+10,y:5*T+4,got:0})}c+=n+1}
  else if(r<.09){const h=1+(rnd()*2|0);for(let i=0;i<h;i++)grid[8-i][c]=2;c+=2}
  else if(r<.17+ep*.004){ents.push({t:"g",x:c*T+2,y:9*T-28,w:28,h:28,vx:-(.7+ep*.025),vy:0,a:1,sq:0});c+=2}
  else if(r<.2+ep*.004){ents.push({t:"s",x:c*T,y:9*T-16,w:32,h:16,vx:0,vy:0,a:1});c+=2}
 }
 lockX=len*T;lockOn=false;
 if(isBoss){bossE={t:"b",x:(len+14)*T,y:5*T,w:64,h:56,vx:-1.3,vy:0,a:1,hp:3,inv:0,jt:80};ents.push(bossE);flag={x:(cols-3)*T,y:128,w:16,h:160,on:false}}
 else flag={x:(len+2)*T,y:128,w:16,h:160,on:true};
 p={x:2*T,y:8*T-6,w:24,h:30,vx:0,vy:0,d:1,onG:false,buf:0,coy:0,inv:0,sx:2*T,sy:8*T-6,st:0};
 hearts=3;coinsN=0;cam=0;
}
function solid(c,r){if(c<0||c>=cols)return true;if(r<0||r>=ROWS)return false;return grid[r][c]>0}
function move(e){
 const f={x:0,g:0,h:null};e.x+=e.vx;
 let r0=Math.floor(e.y/T),r1=Math.floor((e.y+e.h-1)/T);
 if(e.vx>0){const c=Math.floor((e.x+e.w)/T);for(let r=r0;r<=r1;r++)if(solid(c,r)){e.x=c*T-e.w;f.x=1;break}}
 else if(e.vx<0){const c=Math.floor(e.x/T);for(let r=r0;r<=r1;r++)if(solid(c,r)){e.x=(c+1)*T;f.x=1;break}}
 e.vy=Math.min(e.vy+GR,12);e.y+=e.vy;
 const c0=Math.floor(e.x/T),c1=Math.floor((e.x+e.w-1)/T);
 if(e.vy>0){const r=Math.floor((e.y+e.h)/T);for(let c=c0;c<=c1;c++)if(solid(c,r)){e.y=r*T-e.h;e.vy=0;f.g=1;break}}
 else if(e.vy<0){const r=Math.floor(e.y/T);for(let c=c0;c<=c1;c++)if(solid(c,r)){e.y=(r+1)*T;e.vy=0;f.h=[c,r];break}}
 return f}
function burst(x,y,col,n){for(let i=0;i<n;i++)parts.push({x,y,vx:(Math.random()-.5)*5,vy:-Math.random()*5,l:30+Math.random()*20,c:col,s:3+Math.random()*3})}
function bump(h){const[c,r]=h,v=grid[r][c];
 if(v===3){grid[r][c]=4;coinsN++;score+=100;beep(988,.1);beep(1319,.2);burst(c*T+16,r*T,"#ffc83d",8)}
 else if(v===2){grid[r][c]=0;score+=10;beep(140,.12,"sawtooth");burst(c*T+16,r*T+16,th.dk,10)}}
function hurt(){if(p.inv>0)return;hearts--;p.inv=100;p.vy=-6;p.vx=-p.d*4;beep(160,.3,"sawtooth",.07);shake=10;if(hearts<=0)end("over")}
function pit(){hearts--;beep(120,.4,"sawtooth");if(hearts<=0){end("over");return}p.x=p.sx;p.y=p.sy;p.vx=p.vy=0;p.inv=100}
function ov(a,b,c,s){document.getElementById("ti").textContent=a;document.getElementById("su").innerHTML=b;document.getElementById("go").textContent=c;document.getElementById("sel").style.display=s?"flex":"none";document.getElementById("ov").className="";document.getElementById("epn").textContent="Épisode "+ep;document.getElementById("pv").disabled=ep<=1;document.getElementById("nx").disabled=ep>=unl}
function end(s){state=s;if(s==="over")ov("Oups !","Un ennemi t’a eu.<br>Retente l’épisode "+ep+".","Réessayer",0);
 else{if(ep<20&&ep+1>unl){unl=ep+1;try{localStorage.setItem("zario_u",unl)}catch(e){}}
  beep(523,.15);setTimeout(()=>beep(659,.15),150);setTimeout(()=>beep(784,.3),300);
  ov(ep===20?"Bravo !":"Épisode "+ep+" gagné","Pièces : "+coinsN+"<br>Score : "+score,ep===20?"Menu":"Épisode suivant",0)}}
function start(){build();state="play";document.getElementById("ov").className="h"}
function upd(){
 t++;if(state!=="play")return;
 const d=(keys.r?1:0)-(keys.l?1:0);
 if(d){p.vx+=d*.55;p.d=d}else p.vx*=.78;
 p.vx=Math.max(-3.2,Math.min(3.2,p.vx));if(Math.abs(p.vx)<.05)p.vx=0;
 if(p.buf>0)p.buf--;p.coy=p.onG?6:p.coy-1;
 if(p.buf>0&&p.coy>0){p.vy=-10.5;p.buf=0;p.coy=0;beep(440,.15);burst(p.x+12,p.y+30,"#fff1cf",4)}
 if(!keys.j&&p.vy<-4)p.vy=-4;
 const f=move(p);p.onG=!!f.g;if(f.h)bump(f.h);
 if(p.inv>0)p.inv--;
 if(p.onG&&t%20===0){const c=Math.floor((p.x+12)/T);if(gnd[c]&&gnd[c-1]&&gnd[c+1]){p.sx=p.x;p.sy=p.y}}
 if(isBoss&&p.x>lockX+60)lockOn=true;
 p.x=Math.max(p.x,lockOn?lockX:0);p.x=Math.min(p.x,cols*T-p.w);
 if(p.y>H+60)pit();
 cam=Math.max(lockOn?lockX:0,Math.min(p.x-W*.4,cols*T-W));
 for(const c of coinsL)if(!c.got&&Math.abs(c.x-p.x)<40&&p.x<c.x+14&&p.x+p.w>c.x&&p.y<c.y+16&&p.y+p.h>c.y){c.got=1;coinsN++;score+=50;beep(1175,.08);burst(c.x+6,c.y+6,"#ffc83d",4)}
 for(const e of ents){
  if(!e.a){if(e.sq>0)e.sq--;continue}
  if(Math.abs(e.x-p.x)>W+150)continue;
  if(e.t==="g"){const f2=move(e);if(f2.x)e.vx*=-1;const fc=Math.floor((e.x+(e.vx>0?e.w:0))/T);if(f2.g&&!solid(fc,Math.floor((e.y+e.h)/T)))e.vx*=-1;if(e.y>H+80)e.a=0}
  else if(e.t==="b"){
   e.jt--;if(e.inv>0)e.inv--;
   const dir=p.x<e.x?-1:1,sp=1.3+(3-e.hp)*.5;e.vx=dir*sp;
   if(e.jt<=0&&e.vy===0){e.vy=-11;e.jt=70+Math.random()*50}
   move(e);e.x=Math.max(lockX,Math.min(e.x,cols*T-e.w))}
  if(p.x<e.x+e.w&&p.x+p.w>e.x&&p.y<e.y+e.h&&p.y+p.h>e.y){
   if(e.t==="s")hurt();
   else if(p.vy>0&&p.y+p.h-p.vy<=e.y+e.h*.55){
    if(e.t==="g"){e.a=0;e.sq=20;score+=200;p.vy=-7;beep(300,.1);burst(e.x+14,e.y+20,th.dk,8)}
    else if(e.inv<=0){e.hp--;e.inv=80;p.vy=-10;score+=500;beep(200,.2,"sawtooth");shake=12;burst(e.x+32,e.y+10,"#ffc83d",14);
     if(e.hp<=0){e.a=0;flag.on=true;burst(e.x+32,e.y+28,"#ff5a3c",30);beep(90,.6,"sawtooth",.08)}}
   }else if(e.t==="g"||e.inv<=0)hurt()}
 }
 if(flag.on&&p.x+p.w>flag.x&&p.x<flag.x+flag.w)end("win");
 for(const q of parts){q.x+=q.vx;q.y+=q.vy;q.vy+=.25;q.l--}parts=parts.filter(q=>q.l>0);
 if(p.onG&&Math.abs(p.vx)>2.5&&t%8===0)burst(p.x+12,p.y+30,th.tp,1);
}
function rep(sp,gap,fn){const per=gap,off=((cam*sp)%per+per)%per;for(let x=-off-per;x<W+per;x+=per)fn(x,Math.floor((x+cam*sp)/per))}
function hills(col,sp,base,amp,fr){g.fillStyle=col;g.beginPath();g.moveTo(0,H);for(let x=0;x<=W+16;x+=16){const u=x+cam*sp;g.lineTo(x,base+Math.sin(u*fr)*amp+Math.sin(u*fr*2.7)*amp*.4)}g.lineTo(W+16,H);g.fill()}
function bg(){
 const gr=g.createLinearGradient(0,0,0,H*.8);gr.addColorStop(0,th.s[0]);gr.addColorStop(1,th.s[1]);g.fillStyle=gr;g.fillRect(0,0,W,H);
 const k=Math.floor((ep-1)/5);
 if(k===1){g.fillStyle="#fff7c8";g.beginPath();g.arc(480,70,34,0,7);g.fill();g.fillStyle="rgba(255,247,200,.3)";g.beginPath();g.arc(480,70,52,0,7);g.fill()}
 if(k===3){g.fillStyle="#f6e9c8";g.beginPath();g.arc(120,64,26,0,7);g.fill();g.fillStyle=th.s[0];g.beginPath();g.arc(130,58,24,0,7);g.fill()}
 if(k===2||k===1){g.fillStyle="rgba(255,255,255,.75)";rep(.15,260,(x,i)=>{const y=40+(i*37%60+60)%60;g.fillRect(x+10,y,70,14);g.fillRect(x+24,y-10,40,12);g.fillRect(x,y+8,90,8)})}
 hills(th.f,.2,200,30,.006);hills(th.nr,.4,235,22,.011);
 if(k===0)rep(.5,200,(x,i)=>{g.fillStyle="#f8e6c4";g.fillRect(x+20,222,96,70);g.fillStyle="#7a4a2a";g.fillRect(x+20,218,96,6);g.fillStyle="#3a2014";g.beginPath();g.arc(x+68,262,17,Math.PI,0);g.fillRect(x+51,262,34,30);g.fill()});
 if(k===1)rep(.5,240,(x,i)=>{g.fillStyle="#3f8f4a";g.fillRect(x+30,236,12,56);g.fillRect(x+14,250,8,20);g.fillRect(x+14,264,20,6);g.fillRect(x+50,246,8,18);g.fillRect(x+38,258,20,6)});
 if(k===3)rep(.5,170,(x,i)=>{g.fillStyle="#1a1124";g.fillRect(x+20,170,40,122);g.fillStyle="#ffb03c";const fl=3+Math.sin(t*.3+i)*2;g.beginPath();g.ellipse(x+40,196,5,9+fl,0,0,7);g.fill();g.fillStyle="#fff2a0";g.beginPath();g.ellipse(x+40,200,2.5,5,0,0,7);g.fill()});
}
function tile(c,r,v){const x=c*T-cam,y=r*T;
 if(v===1){g.fillStyle=th.gr;g.fillRect(x,y,T,T);if(r===9||!solid(c,r-1)){g.fillStyle=th.tp;g.fillRect(x,y,T,8);g.fillStyle=th.dk;g.fillRect(x,y+8,T,2)}
  g.fillStyle=th.dk;g.globalAlpha=.35;const s=(c*7+r*3)%5;g.fillRect(x+4+s*5,y+16,4,4);g.fillRect(x+20-s*2,y+24,5,3);g.globalAlpha=1}
 else if(v===2){g.fillStyle=th.gr==="#4a3a55"?"#6a4a7a":"#b5532f";g.fillRect(x,y,T,T);g.fillStyle="rgba(0,0,0,.35)";g.fillRect(x,y+15,T,2);g.fillRect(x,y+31,T,1);g.fillRect(x+15,y,2,15);g.fillRect(x+7,y+16,2,15);g.fillRect(x+23,y+16,2,15);g.fillStyle="rgba(255,255,255,.25)";g.fillRect(x,y,T,2)}
 else{g.fillStyle=v===3?"#ffc83d":"#7a6a5a";g.fillRect(x,y,T,T);g.strokeStyle="#2b1a12";g.lineWidth=2;g.strokeRect(x+1,y+1,T-2,T-2);
  if(v===3){g.fillStyle="#2b1a12";g.font="16px 'Press Start 2P',monospace";g.fillText("?",x+9,y+23)}}}
function drawP(){
 if(p.inv>0&&Math.floor(p.inv/4)%2)return;
 const x=Math.round(p.x-cam),y=Math.round(p.y);g.save();g.translate(x+12,y);g.scale(p.d,1);g.translate(-12,0);
 const w=Math.abs(p.vx)>.5&&p.onG?Math.floor(t/5)%2:0;
 g.fillStyle="#fff1cf";if(!p.onG){g.fillRect(3,24,8,6);g.fillRect(14,22,8,6)}else{g.fillRect(4+w*2,24,7,6);g.fillRect(13-w*2,24,7,6)}
 g.fillStyle="#2b1a12";g.fillRect(4,28,8,2);g.fillRect(14,28,8,2);
 g.fillStyle="#2a6fdb";g.fillRect(3,15,18,10);g.fillStyle="#f2c14e";g.fillRect(11,15,2,10);
 g.fillStyle="#f2b27a";g.fillRect(20,16,4,5);g.fillRect(0,16,4,5);
 g.fillRect(4,7,16,9);g.fillStyle="#2b1a12";g.fillRect(15,10,3,4);g.fillRect(11,14,10,3);
 g.fillStyle="#d62828";g.fillRect(4,0,16,8);g.fillRect(6,-2,12,3);g.fillStyle="#2b1a12";g.fillRect(1,1,4,2);g.fillRect(0,3,2,6);
 g.restore()}
function drawE(e){
 const x=Math.round(e.x-cam),y=Math.round(e.y);if(x<-80||x>W+80)return;
 if(e.t==="s"){g.fillStyle="#d8d8e0";for(let i=0;i<4;i++){g.beginPath();g.moveTo(x+i*8,y+16);g.lineTo(x+i*8+4,y);g.lineTo(x+i*8+8,y+16);g.fill()}return}
 if(e.t==="g"){const fl=e.a?(Math.floor(t/8)%2)*2:0;
  if(!e.a){g.fillStyle="#6b3a1e";g.fillRect(x,y+22,28,6);return}
  g.fillStyle="#2b1a12";g.fillRect(x+3+fl,y+22,5,6);g.fillRect(x+20-fl,y+22,5,6);
  g.fillStyle=th.gr==="#4a3a55"?"#8a3a9a":"#7a4220";g.beginPath();g.ellipse(x+14,y+14,14,12,0,0,7);g.fill();
  g.fillStyle="#fff";g.fillRect(x+6,y+8,7,7);g.fillRect(x+16,y+8,7,7);g.fillStyle="#000";g.fillRect(x+9,y+10,3,4);g.fillRect(x+16,y+10,3,4);
  g.fillStyle="#2b1a12";g.fillRect(x+5,y+6,8,2);g.fillRect(x+16,y+6,8,2);return}
 if(e.inv>0&&Math.floor(e.inv/4)%2)return;
 const col=ep===5?"#8a4b1f":ep===20?"#2a2a3a":"#6a2d9a";
 g.fillStyle=col;g.beginPath();g.roundRect(x,y+10,64,46,14);g.fill();
 g.fillStyle="#fff";g.fillRect(x+14,y+22,14,12);g.fillRect(x+38,y+22,14,12);g.fillStyle="#d00";g.fillRect(x+20,y+26,6,8);g.fillRect(x+40,y+26,6,8);
 g.fillStyle="#2b1a12";g.fillRect(x+10,y+17,20,4);g.fillRect(x+36,y+17,20,4);
 if(ep===5){g.fillStyle=col;g.fillRect(x-14,y+24,16,10);g.fillRect(x+62,y+24,16,10);g.fillRect(x+50,y-18,10,34);g.fillRect(x+30,y-26,30,10);g.fillStyle="#d00";g.fillRect(x+28,y-18,6,10)}
 else if(ep===20){g.fillStyle="#ffc83d";g.fillRect(x+6,y-2,52,12);for(let i=0;i<4;i++)g.fillRect(x+6+i*16,y-12,10,12)}
 else{g.fillStyle="#3a1a5a";g.beginPath();g.moveTo(x+6,y+12);g.lineTo(x+32,y-28);g.lineTo(x+58,y+12);g.fill();g.fillRect(x-4,y+8,72,6)}
 g.fillStyle="#2b1a12";g.fillRect(x+4,y-38,56,10);g.fillStyle="#ff4a3a";g.fillRect(x+6,y-36,Math.max(0,e.hp)*17.3,6)}
function draw(){
 g.save();if(shake>0){g.translate((Math.random()-.5)*shake,(Math.random()-.5)*shake);shake--}
 bg();
 const c0=Math.floor(cam/T),c1=c0+Math.ceil(W/T)+1;
 for(let r=0;r<ROWS;r++)for(let c=c0;c<=c1&&c<cols;c++){const v=grid[r][c];if(v)tile(c,r,v)}
 for(const c of coinsL)if(!c.got){const x=c.x-cam;if(x<-20||x>W+20)continue;const w=Math.abs(Math.cos(t*.1+c.x))*6+2;g.fillStyle="#ffc83d";g.fillRect(x+6-w/2,c.y,w,14);g.fillStyle="#fff3a0";g.fillRect(x+6-w/2,c.y+2,Math.max(1,w/3),10)}
 if(flag.on){const x=flag.x-cam;g.fillStyle="#eee";g.fillRect(x+6,flag.y,4,flag.h);g.fillStyle="#ffc83d";g.beginPath();g.arc(x+8,flag.y,6,0,7);g.fill();g.fillStyle="#d62828";const wv=Math.sin(t*.15)*3;g.beginPath();g.moveTo(x+10,flag.y+6);g.lineTo(x+44,flag.y+16+wv);g.lineTo(x+10,flag.y+34);g.fill()}
 else if(isBoss){const x=flag.x-cam;g.fillStyle="rgba(255,255,255,.15)";g.fillRect(x+6,flag.y,4,flag.h)}
 for(const e of ents)if(e.a||e.sq>0)drawE(e);
 if(state==="play"||state==="win")drawP();
 for(const q of parts){g.globalAlpha=Math.min(1,q.l/20);g.fillStyle=q.c;g.fillRect(q.x-cam,q.y,q.s,q.s)}g.globalAlpha=1;
 g.restore();
 g.fillStyle="rgba(29,18,16,.55)";g.fillRect(0,0,W,26);
 g.font="10px 'Press Start 2P',monospace";g.fillStyle="#ff5a5a";g.fillText("♥".repeat(Math.max(0,hearts)),10,18);
 g.fillStyle="#ffc83d";g.beginPath();g.arc(120,13,6,0,7);g.fill();g.fillStyle="#fff1cf";g.fillText("x"+coinsN,132,18);
 g.fillText("Ép."+ep+" "+th.n,225,18);g.textAlign="right";g.fillText(String(score).padStart(6,"0"),W-10,18);g.textAlign="left";
 if(isBoss&&bossE&&bossE.a&&lockOn){g.fillStyle="#ffc83d";g.textAlign="center";g.fillText(BN[ep],W/2,48);g.textAlign="left"}
}
let last=0,acc=0;
function loop(ts){acc+=Math.min(50,ts-last);last=ts;while(acc>=16.67){upd();acc-=16.67}draw();requestAnimationFrame(loop)}
document.querySelectorAll("[data-k]").forEach(b=>{const k=b.dataset.k;
 const dn=e=>{e.preventDefault();b.setPointerCapture(e.pointerId);keys[k]=1;b.classList.add("on");if(k==="j"&&p)p.buf=7;beep(1,.01,"sine",.001)};
 const up=e=>{keys[k]=0;b.classList.remove("on")};
 b.addEventListener("pointerdown",dn);b.addEventListener("pointerup",up);b.addEventListener("pointercancel",up);b.addEventListener("lostpointercapture",up)});
addEventListener("contextmenu",e=>e.preventDefault());
addEventListener("keydown",e=>{const m={ArrowLeft:"l",KeyA:"l",ArrowRight:"r",KeyD:"r",ArrowUp:"j",KeyW:"j",Space:"j"}[e.code];if(m){e.preventDefault();if(m==="j"&&!keys.j&&p)p.buf=7;keys[m]=1}});
addEventListener("keyup",e=>{const m={ArrowLeft:"l",KeyA:"l",ArrowRight:"r",KeyD:"r",ArrowUp:"j",KeyW:"j",Space:"j"}[e.code];if(m)keys[m]=0});
document.getElementById("pv").onclick=()=>{ep=Math.max(1,ep-1);build();ov("ZARIO",TH[Math.floor((ep-1)/5)].n,"Jouer",1)};
document.getElementById("nx").onclick=()=>{ep=Math.min(unl,ep+1);build();ov("ZARIO",TH[Math.floor((ep-1)/5)].n,"Jouer",1)};
document.getElementById("go").onclick=()=>{
 if(state==="win"){if(ep>=20){ep=1;state="title";build();ov("ZARIO",TH[0].n,"Jouer",1);return}ep++}
 else if(state==="title")beep(600,.1);
 start()};
build();ov("ZARIO",TH[0].n,"Jouer",1);requestAnimationFrame(loop);
