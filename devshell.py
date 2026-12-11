#!/usr/bin/env python3
"""DevShell - backend Termux + UI terminal keren (tanpa dependensi, Python stdlib saja).
Jalankan:  python devshell.py   lalu buka http://127.0.0.1:8765 di Chrome.
"""
import os, sys, json, shutil, signal, secrets, subprocess, platform
from http.server import ThreadingHTTPServer, BaseHTTPRequestHandler

HOST = "127.0.0.1"  # hanya lokal, aman
PORT = int(os.environ.get("PORT", 8765))
TOKEN = os.environ.get("DEVSHELL_TOKEN") or secrets.token_urlsafe(9)
STATE = {"cwd": os.path.expanduser("~")}
SHELL = shutil.which("bash") or shutil.which("sh") or "/bin/sh"

MANIFEST = {
    "name": "DevShell", "short_name": "DevShell", "start_url": "/",
    "display": "standalone", "background_color": "#070b14", "theme_color": "#070b14",
    "icons": [{"src": "/icon.svg", "sizes": "any", "type": "image/svg+xml", "purpose": "any"}],
}
ICON = ('<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 100"><rect width="100" height="100" rx="22" fill="#070b14"/>'
        '<path d="M24 34l20 16-20 16" fill="none" stroke="#00ffa3" stroke-width="9" stroke-linecap="round" stroke-linejoin="round"/>'
        '<path d="M54 68h24" stroke="#7c5cff" stroke-width="9" stroke-linecap="round"/></svg>')

HTML = r"""<!doctype html><html lang="id"><head><meta charset="utf-8">
<title>DevShell</title>
<meta name="viewport" content="width=device-width,initial-scale=1,viewport-fit=cover">
<meta name="theme-color" content="#070b14"><link rel="manifest" href="/manifest.json"><link rel="icon" href="/icon.svg">
<style>
:root{--bg:#070b14;--card:#0e1524;--line:#1b2640;--fg:#d7e3ff;--dim:#6b7fa8;--g:#00ffa3;--p:#7c5cff;--r:#ff5c7a;--y:#ffd166}
*{box-sizing:border-box;-webkit-tap-highlight-color:transparent}
html,body{height:100%;margin:0;background:var(--bg);color:var(--fg);font-family:ui-monospace,Menlo,Consolas,monospace}
body{display:flex;flex-direction:column;padding:env(safe-area-inset-top) 0 env(safe-area-inset-bottom);
background:radial-gradient(900px 400px at 85% -10%,#7c5cff22,transparent),radial-gradient(700px 400px at -10% 110%,#00ffa31a,transparent),var(--bg)}
header{display:flex;align-items:center;gap:10px;padding:10px 14px;border-bottom:1px solid var(--line);background:#0a1020cc;backdrop-filter:blur(8px)}
.logo{font-weight:800;letter-spacing:.5px;background:linear-gradient(90deg,var(--g),var(--p));-webkit-background-clip:text;background-clip:text;color:transparent;font-size:17px}
.dot{width:9px;height:9px;border-radius:50%;background:var(--dim);box-shadow:0 0 0 0 #0000}
.dot.on{background:var(--g);box-shadow:0 0 10px var(--g)}.dot.busy{background:var(--y);box-shadow:0 0 10px var(--y)}
.sp{flex:1}.hbtn{background:none;border:1px solid var(--line);color:var(--dim);border-radius:8px;padding:5px 9px;font:inherit;font-size:12px}
.chips{display:flex;gap:8px;overflow-x:auto;padding:9px 14px;scrollbar-width:none}.chips::-webkit-scrollbar{display:none}
.chip{flex:none;border:1px solid var(--line);background:var(--card);color:var(--fg);border-radius:20px;padding:6px 12px;font:inherit;font-size:12px}
.chip:active{border-color:var(--g);color:var(--g)}
#out{flex:1;overflow-y:auto;margin:0 10px;padding:12px;border:1px solid var(--line);border-radius:14px;background:#050913cc;font-size:13px;line-height:1.5;white-space:pre-wrap;word-break:break-word}
.cmd{color:var(--g)}.cmd b{color:var(--p)}.err{color:var(--r)}.sys{color:var(--dim)}
form{display:flex;align-items:center;gap:8px;margin:10px;padding:8px 10px;border:1px solid var(--line);border-radius:14px;background:var(--card)}
form:focus-within{border-color:var(--g);box-shadow:0 0 14px #00ffa322}
#ps{color:var(--g);font-size:12px;max-width:34%;overflow:hidden;text-overflow:ellipsis;white-space:nowrap;direction:rtl;text-align:left}
#in{flex:1;min-width:0;background:none;border:0;outline:0;color:var(--fg);font:inherit;font-size:14px}
.go{background:linear-gradient(135deg,var(--g),var(--p));border:0;color:#04101a;font-weight:800;border-radius:10px;padding:8px 14px;font:inherit}
.go.stop{background:var(--r);color:#fff}
#lock{position:fixed;inset:0;background:#070b14f2;display:none;align-items:center;justify-content:center;z-index:9}
#lock div{width:min(340px,86vw);padding:22px;border:1px solid var(--line);border-radius:18px;background:var(--card);text-align:center}
#lock input{width:100%;margin:14px 0;padding:11px;border-radius:10px;border:1px solid var(--line);background:#050913;color:var(--fg);font:inherit;text-align:center}
</style></head><body>
<header><span class="dot" id="dot"></span><span class="logo">DEVSHELL</span><span class="sp"></span>
<button class="hbtn" id="clr">clear</button><button class="hbtn" id="lo">lock</button></header>
<div class="chips" id="chips"></div>
<div id="out"></div>
<form id="f"><span id="ps">~</span><input id="in" autocomplete="off" autocapitalize="off" autocorrect="off" spellcheck="false" placeholder="ketik perintah…" enterkeyhint="send"><button class="go" id="go">RUN</button></form>
<div id="lock"><div><div class="logo" style="font-size:22px">DEVSHELL</div><p class="sys" style="font-size:12px">Masukkan token yang tampil di Termux</p>
<input id="tk" type="password" placeholder="token"><button class="go" id="tkb" style="width:100%">MASUK</button></div></div>
<script>
const $=id=>document.getElementById(id);let token=localStorage.dsToken||"",busy=false,ctrl=null,hist=JSON.parse(localStorage.dsHist||"[]"),hi=0,cwd="~";
const QUICK=["ls -la","pwd","pkg update -y","git status","python --version","node -v","df -h ~","top -bn1 | head -15","termux-battery-status","ip a | head -20"];
const strip=s=>s.replace(/\x1b\[[0-9;?]*[ -\/]*[@-~]/g,"").replace(/\r(?!\n)/g,"\n");
function add(t,c){const s=document.createElement("span");if(c)s.className=c;s.textContent=t;$("out").appendChild(s);$("out").scrollTop=1e9;return s}
function dot(m){$("dot").className="dot "+m}
function lock(){$("lock").style.display="flex"}
async function api(p,o={}){o.headers=Object.assign({"X-Token":token},o.headers||{});const r=await fetch(p,o);if(r.status==401){localStorage.removeItem("dsToken");token="";lock();throw new Error("token salah")}return r}
function setCwd(p){cwd=p;const h=p.replace(/^\/data\/data\/com\.termux\/files\/home/,"~");$("ps").textContent=h+" $"}
async function init(){try{const j=await (await api("/api/info")).json();setCwd(j.cwd);dot("on");
add("DevShell siap • "+j.user+"@"+j.host+" • "+j.os+" • py "+j.py+"\n","sys")}catch(e){dot("");add(e.message+"\n","err")}}
async function run(cmd){if(!cmd.trim()||busy)return;hist.push(cmd);hist=hist.slice(-100);localStorage.dsHist=JSON.stringify(hist);hi=hist.length;
const c=add("",""+"cmd");c.innerHTML="<b></b> ";c.firstChild.textContent=$("ps").textContent;c.append(cmd+"\n");
busy=true;dot("busy");$("go").textContent="STOP";$("go").classList.add("stop");ctrl=new AbortController();let buf="";
try{const r=await api("/api/exec",{method:"POST",body:JSON.stringify({cmd}),signal:ctrl.signal});const rd=r.body.getReader(),dec=new TextDecoder();
while(true){const {done,value}=await rd.read();if(done)break;buf+=dec.decode(value,{stream:true});
const i=buf.indexOf("\u0000EXIT:");const shown=i<0?buf:buf.slice(0,i);
if(i<0){const k=buf.length;add(strip(buf));buf=""}else{add(strip(shown));const m=buf.slice(i+6).split("|");
setCwd(m[1]||cwd);if(m[0]!=="0")add("[exit "+m[0]+"]\n","err");buf="";}}}
catch(e){if(e.name==="AbortError")add("^C\n","err");else add(e.message+"\n","err")}
busy=false;dot("on");$("go").textContent="RUN";$("go").classList.remove("stop")}
$("f").onsubmit=e=>{e.preventDefault();if(busy){ctrl&&ctrl.abort();return}const v=$("in").value;$("in").value="";run(v)};
$("in").onkeydown=e=>{if(e.key==="ArrowUp"&&hi>0){$("in").value=hist[--hi];e.preventDefault()}else if(e.key==="ArrowDown"){hi=Math.min(hi+1,hist.length);$("in").value=hist[hi]||""}};
$("clr").onclick=()=>$("out").textContent="";$("lo").onclick=()=>{localStorage.removeItem("dsToken");token="";lock()};
$("tkb").onclick=()=>{token=$("tk").value.trim();localStorage.dsToken=token;$("lock").style.display="none";$("tk").value="";init()};
QUICK.forEach(q=>{const b=document.createElement("button");b.className="chip";b.textContent=q;b.onclick=()=>run(q);$("chips").appendChild(b)});
token?init():lock();
</script></body></html>"""


class H(BaseHTTPRequestHandler):
    def log_message(self, *a): pass

    def _send(self, code, body, ctype="text/html; charset=utf-8"):
        b = body if isinstance(body, bytes) else body.encode()
        self.send_response(code); self.send_header("Content-Type", ctype)
        self.send_header("Content-Length", str(len(b))); self.end_headers(); self.wfile.write(b)

    def _auth(self):
        if secrets.compare_digest(self.headers.get("X-Token", ""), TOKEN): return True
        self._send(401, "unauthorized", "text/plain"); return False

    def do_GET(self):
        if self.path == "/": self._send(200, HTML)
        elif self.path == "/manifest.json": self._send(200, json.dumps(MANIFEST), "application/json")
        elif self.path == "/icon.svg": self._send(200, ICON, "image/svg+xml")
        elif self.path == "/api/info":
            if not self._auth(): return
            self._send(200, json.dumps({"cwd": STATE["cwd"], "user": os.environ.get("USER", "termux"),
                "host": platform.node() or "localhost", "os": platform.system(), "py": platform.python_version()}), "application/json")
        else: self._send(404, "not found", "text/plain")

    def do_POST(self):
        if self.path != "/api/exec" or not self._auth(): return
        n = int(self.headers.get("Content-Length", 0))
        cmd = json.loads(self.rfile.read(n) or b"{}").get("cmd", "").strip()
        self.send_response(200); self.send_header("Content-Type", "text/plain; charset=utf-8")
        self.send_header("Cache-Control", "no-store"); self.end_headers()
        code = 0
        try:
            if cmd == "cd" or cmd.startswith("cd "):
                t = os.path.expanduser(cmd[3:].strip() or "~")
                t = os.path.normpath(os.path.join(STATE["cwd"], t))
                if os.path.isdir(t): STATE["cwd"] = t
                else: self.wfile.write(f"cd: tidak ada: {t}\n".encode()); code = 1
            else:
                p = subprocess.Popen([SHELL, "-c", cmd], cwd=STATE["cwd"], stdout=subprocess.PIPE,
                                     stderr=subprocess.STDOUT, stdin=subprocess.DEVNULL, start_new_session=True)
                try:
                    while True:
                        d = os.read(p.stdout.fileno(), 4096)
                        if not d: break
                        self.wfile.write(d); self.wfile.flush()
                    code = p.wait()
                except (BrokenPipeError, ConnectionResetError):
                    os.killpg(p.pid, signal.SIGTERM); return
            self.wfile.write(f"\x00EXIT:{code}|{STATE['cwd']}".encode()); self.wfile.flush()
        except (BrokenPipeError, ConnectionResetError): pass


if __name__ == "__main__":
    print(f"\n  DEVSHELL jalan di  http://{HOST}:{PORT}\n  TOKEN: {TOKEN}\n")
    print("  Buka di Chrome → menu ⋮ → 'Tambahkan ke layar utama' untuk jadi aplikasi.\n")
    try: ThreadingHTTPServer((HOST, PORT), H).serve_forever()
    except KeyboardInterrupt: print("\nbye")
