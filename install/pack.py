"""Joins the built apps, the installer and the guides in lucido-installer.zip. Run from anywhere, after building: python3 install/pack.py [output folder]"""
import base64, mimetypes, os, re, shutil, subprocess, sys, zipfile
from pathlib import Path
import markdown
from markdown.extensions.toc import slugify_unicode
R = Path(__file__).resolve().parent.parent; out = Path(sys.argv[1] if len(sys.argv) > 1 else R / "dist"); d = out / "lucido-installer"
APPS = {"rumo-phone": "rumo/celular/build/outputs/apk/completo/release/celular-completo-release.apk", "rumo-watch": "rumo/relogio/build/outputs/apk/completo/release/relogio-completo-release.apk",
        "rumo-face": "rumo/mostrador/build/outputs/apk/completo/release/mostrador-completo-release.apk", "rumo-ponteiros": "rumo/ponteiros/build/outputs/apk/release/ponteiros-release.apk", "rumo-mapa": "rumo/mapa/build/outputs/apk/release/mapa-release.apk",
        "limiar-phone": "android/celular/build/outputs/apk/release/celular-release.apk", "limiar-watch": "android/relogio/build/outputs/apk/release/relogio-release.apk"}
shutil.rmtree(d, ignore_errors=True); (d / "apps").mkdir(parents=True)
for n, p in APPS.items(): shutil.copy(R / p, d / "apps" / f"{n}.apk"); shutil.copy(R / p, out / f"{n}.apk")
for n in ("install.bat", "instalar.bat", "watch.bat", "relogio.bat", "README.txt"): shutil.copy(R / "install" / n, d)
for n in ("LICENSE.md", "NOTICE.md"): shutil.copy(R / n, d)
shutil.copytree(R / "mask", d / "mask")
CSS = "body{font:18px/1.6 system-ui,sans-serif;max-width:820px;margin:40px auto;padding:0 20px;color:#1b1f30}img{max-width:100%;border-radius:12px}table{border-collapse:collapse}td,th{border:1px solid #c9cede;padding:8px 12px;text-align:left}blockquote{border-left:4px solid #e08a3c;margin:0;padding:2px 18px;background:#fff5ea}code{background:#eef0f7;padding:2px 5px;border-radius:4px}"
def dados(m): p = R / "docs" / m[1]; return f'src="data:{mimetypes.guess_type(p)[0]};base64,{base64.b64encode(p.read_bytes()).decode()}"'
CSS += "#idioma{position:sticky;top:0;background:#fff;padding:12px 0;display:flex;gap:8px;z-index:1}#idioma button{font:inherit;padding:8px 20px;border:1px solid #c9cede;border-radius:99px;background:#fff;cursor:pointer}#idioma button[aria-pressed=true]{background:#e08a3c;border-color:#e08a3c;color:#1a1208;font-weight:700}h2,h3{scroll-margin-top:70px}table{display:block;overflow-x:auto}"
def guia(n):
    m = (R / "docs" / f"{n}.md").read_text("utf-8"); m = re.sub(r"^.*\]\(INSTAL\w+\.md\)\n", "", m, count=1, flags=re.M)
    h = markdown.markdown(m, extensions=["tables", "sane_lists", "toc"], extension_configs={"toc": {"slugify": slugify_unicode}}); h = re.sub(r'src="(images/[^"]+)"', dados, h)
    return re.sub(r'href="\.\./', 'href="https://github.com/murilonerdx/rumo-limiar/blob/main/', h)
# Both files hold both languages, with a button to switch. Only the first language shown changes.
G = {"en": guia("INSTALL"), "pt": guia("INSTALAR")}
JS = "function ver(l){for(const x of['pt','en']){document.getElementById('g-'+x).hidden=x!=l;document.getElementById('b-'+x).setAttribute('aria-pressed',x==l)}document.documentElement.lang=l=='pt'?'pt-BR':'en'}"
for n, l in (("INSTALL", "en"), ("INSTALAR", "pt")):
    (d / f"{n}.html").write_text(f'<!doctype html><html lang="{l}"><meta charset="utf-8"><meta name="viewport" content="width=device-width"><title>Rumo + Limiar</title><style>{CSS}</style><div id="idioma"><button id="b-pt" onclick="ver(\'pt\')">Português</button><button id="b-en" onclick="ver(\'en\')">English</button></div><main id="g-pt">{G["pt"]}</main><main id="g-en">{G["en"]}</main><script>{JS};ver("{l}")</script></html>', "utf-8")
with zipfile.ZipFile(out / "lucido-installer.zip", "w", zipfile.ZIP_DEFLATED) as z:
    for f in sorted(d.rglob("*")):
        if f.is_file(): z.write(f, f.relative_to(out))
print(out / "lucido-installer.zip")

# The Windows program carries the same apps inside it. Needs Go.
app = R / "install" / "app"
for n in APPS: shutil.copy(d / "apps" / f"{n}.apk", app / "apps")
subprocess.run(["go", "build", "-trimpath", "-ldflags", "-s -w -H windowsgui", "-o", str((out / "RumoLimiar.exe").resolve()), "."], cwd=app, check=True, env={**os.environ, "GOOS": "windows", "GOARCH": "amd64", "CGO_ENABLED": "0"})
print(out / "RumoLimiar.exe")
