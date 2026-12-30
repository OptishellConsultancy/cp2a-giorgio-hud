#!/usr/bin/env python3
"""Draw the patcher's whole screen on a computer and save it as docs/images/patcher.gif.

A redraw of app/src/hud/back/MainActivity.java and NeonView.java, not a capture
from the box: change the text or colours there and change them here too.
Needs Google Chrome, ImageMagick (`magick`) and internet for the Roboto font.
"""
import os
import subprocess
import tempfile

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "docs/images/patcher.gif")
CHROME = "/Applications/Google Chrome.app/Contents/MacOS/Google Chrome"
FPS, SECONDS, COLUMNS = 10, 9.6, 8
WIDTH, HEIGHT = 1280, 1077  # the whole page, title to last panel
FRAMES = round(FPS * SECONDS)
ROWS = -(-FRAMES // COLUMNS)

PAGE = """<!doctype html><meta charset="utf-8">
<link href="https://fonts.googleapis.com/css2?family=Roboto+Condensed:ital,wght@0,400;0,700;1,700&display=block" rel="stylesheet">
<body style="margin:0;background:#000"><canvas id="sheet"></canvas><script>
const W=1280,FPS=%(fps)d,N=%(frames)d,COLS=%(columns)d,ROWS=%(rows)d;
const YELLOW='#FCEE0A',BLACK='#0A0A0F',CYAN='#02D7F2',RED='#FF2A6D',FACE='"Roboto Condensed"';
const PANELS=[
 ['WHAT IT DOES',['Tilting the knob left used to throw you out of Android Auto.','Now Android Auto comes straight back.']],
 ['TILT LEFT',['Map  \u25b8  small player  \u25b8  apps page','Any other screen  \u25b8  map + music']],
 ['THEN',['Turn the knob to move, press to choose.']],
 ['EXIT TO THE APP SCREEN',['Tilt left, then tilt again as soon as','Android Auto reappears (within 2.5 s).']],
 ['LIMITS',['Tilt right, up and down send the box nothing.','After a restart the patcher switches itself on.']]];
const HEIGHT=198+PANELS.reduce((s,p)=>s+18+98+29*p[1].length,0)+40, H=HEIGHT;

function line(c,x1,y1,x2,y2){c.beginPath();c.moveTo(x1,y1);c.lineTo(x2,y2);c.stroke();}
function glow(c,text,x,y,colour){c.fillStyle=colour;c.shadowColor=colour;c.shadowBlur=14;c.fillText(text,x,y);c.shadowBlur=0;}

function backdrop(c,t){
  c.fillStyle=BLACK;c.fillRect(0,0,W,H);
  const horizon=H*0.45;c.lineWidth=2;c.strokeStyle='rgba(2,215,242,0.22)';
  for(let i=-12;i<=12;i++)line(c,W/2+i*22,horizon,W/2+i*220,H);
  for(let i=0;i<10;i++){const d=(i+(t%%1200)/1200)/10,y=horizon+(H-horizon)*d*d;line(c,0,y,W,y);}
  const scan=(t%%3200)/3200*(H+80);
  for(let i=0;i<8;i++){c.fillStyle='rgba(252,238,10,'+(40-i*5)/255+')';c.fillRect(0,scan-i*8-8,W,8);}
  c.strokeStyle='rgba(252,238,10,0.33)';c.lineWidth=10;
  const slide=(t%%960)/960*36;
  for(const left of [true,false]){
    c.save();c.beginPath();c.rect(left?0:W-18,0,18,H);c.clip();
    for(let y=slide-36;y<H+36;y+=36) left?line(c,-4,y+22,22,y-4):line(c,W-22,y-4,W+4,y+22);
    c.restore();
  }
}

function title(c,t,top){
  const h=130,left=60,right=W-60,cut=36,cx=W/2,y=top+h/2+22,text='ANDROID AUTO PATCHER';
  c.fillStyle=YELLOW;c.beginPath();
  [[left,8],[right-cut,8],[right,8+cut],[right,h-8],[left+cut,h-8],[left,h-8-cut]].forEach((p,i)=>i?c.lineTo(p[0],top+p[1]):c.moveTo(p[0],top+p[1]));
  c.fill();
  c.font='italic 700 64px '+FACE;
  const glitch=t%%2400<260,jolt=glitch?Math.sin(t*0.9)*14:3;
  for(const [colour,dx] of [[CYAN,-jolt],[RED,jolt],[BLACK,0]]){c.fillStyle=colour;c.fillText(text,cx+dx,y);}
  if(glitch){
    const band=20+(Math.floor(t/60)%%5)*(h-60)/5;
    c.save();c.beginPath();c.rect(left,top+band,right-left,14);c.clip();
    c.fillStyle=YELLOW;c.fillRect(left,top+band,right-left,14);
    c.fillStyle=BLACK;c.fillText(text,cx+jolt*2,y);c.restore();
  }
}

function frame(c,t){
  backdrop(c,t);
  c.save();
  c.textAlign='center';c.textBaseline='alphabetic';
  title(c,t+300,16);
  const phase=(t%%1600)/800;
  c.globalAlpha=1-0.65*(phase<1?phase:2-phase);
  c.font='700 26px '+FACE;glow(c,'\u25e2 SYSTEM ONLINE \u25e3',W/2,185,CYAN);
  c.globalAlpha=1;
  let top=217;
  PANELS.forEach(([heading,body],i)=>{
    const height=98+29*body.length,k=Math.max(0,Math.min(1,((t+2000)%%9600-150-i*140)/380)),ease=(1-Math.cos(Math.PI*k))/2;
    const x=210+(1-ease)*(i%%2?220:-220);
    c.globalAlpha=ease;
    c.beginPath();c.roundRect(x,top,860,height,[0,28,0,28]);
    c.fillStyle='rgba(16,16,24,0.85)';c.fill();
    c.lineWidth=2;c.strokeStyle=i%%2?RED:CYAN;c.stroke();
    c.font='700 26px '+FACE;glow(c,'// '+heading+' //',x+430,top+51,YELLOW);
    c.font='400 22px '+FACE;c.fillStyle='#fff';
    body.forEach((s,n)=>c.fillText(s,x+430,top+99+29*n));
    c.globalAlpha=1;top+=height+18;
  });
  c.restore();
}

const sheet=document.getElementById('sheet');sheet.width=W*COLS;sheet.height=H*ROWS;
Promise.all(['italic 700 64px','700 26px','400 22px'].map(f=>document.fonts.load(f+' '+FACE))).then(()=>{
  const c=sheet.getContext('2d');
  for(let n=0;n<N;n++){
    c.save();c.translate(W*(n%%COLS),H*Math.floor(n/COLS));
    c.beginPath();c.rect(0,0,W,H);c.clip();frame(c,n*1000/FPS);c.restore();
  }
});
</script>
"""

with tempfile.TemporaryDirectory() as tmp:
    page, sheet = os.path.join(tmp, "page.html"), os.path.join(tmp, "sheet.png")
    with open(page, "w") as f:
        f.write(PAGE % dict(fps=FPS, frames=FRAMES, columns=COLUMNS, rows=ROWS))
    subprocess.run([CHROME, "--headless=new", "--hide-scrollbars", "--force-device-scale-factor=1",
                    f"--window-size={WIDTH * COLUMNS},{HEIGHT * ROWS}", "--virtual-time-budget=20000",
                    f"--user-data-dir={tmp}/profile", f"--screenshot={sheet}", "file://" + page],
                   check=True, capture_output=True, timeout=90)
    frames = os.path.join(tmp, "f%03d.png")
    subprocess.run(["magick", sheet, "-crop", f"{WIDTH}x{HEIGHT}", "+repage", frames], check=True)
    subprocess.run(["magick", "-delay", str(100 // FPS), "-loop", "0",
                    *[frames % n for n in range(FRAMES)], "-resize", "800x",
                    "+dither", "-colors", "96", "-layers", "optimize", OUT], check=True)
print(OUT, os.path.getsize(OUT) // 1024, "KB")
