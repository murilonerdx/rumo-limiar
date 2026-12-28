"""Joins the built apps, the installer and the guides in lucido-installer.zip. Run from anywhere, after building: python3 install/pack.py [output folder]"""
import base64, mimetypes, re, shutil, sys, zipfile
from pathlib import Path
import markdown
R = Path(__file__).resolve().parent.parent; out = Path(sys.argv[1] if len(sys.argv) > 1 else R / "dist"); d = out / "lucido-installer"
APPS = {"rumo-phone": "rumo/celular/build/outputs/apk/completo/release/celular-completo-release.apk", "rumo-watch": "rumo/relogio/build/outputs/apk/completo/release/relogio-completo-release.apk",
        "rumo-face": "rumo/mostrador/build/outputs/apk/completo/release/mostrador-completo-release.apk", "rumo-ponteiros": "rumo/ponteiros/build/outputs/apk/release/ponteiros-release.apk",
        "limiar-phone": "android/celular/build/outputs/apk/release/celular-release.apk", "limiar-watch": "android/relogio/build/outputs/apk/release/relogio-release.apk"}
shutil.rmtree(d, ignore_errors=True); (d / "apps").mkdir(parents=True)
for n, p in APPS.items(): shutil.copy(R / p, d / "apps" / f"{n}.apk"); shutil.copy(R / p, out / f"{n}.apk")
for n in ("install.bat", "instalar.bat", "README.txt"): shutil.copy(R / "install" / n, d)
shutil.copytree(R / "mask", d / "mask")
CSS = "body{font:18px/1.6 system-ui,sans-serif;max-width:820px;margin:40px auto;padding:0 20px;color:#1b1f30}img{max-width:100%;border-radius:12px}table{border-collapse:collapse}td,th{border:1px solid #c9cede;padding:8px 12px;text-align:left}blockquote{border-left:4px solid #e08a3c;margin:0;padding:2px 18px;background:#fff5ea}code{background:#eef0f7;padding:2px 5px;border-radius:4px}"
def dados(m): p = R / "docs" / m[1]; return f'src="data:{mimetypes.guess_type(p)[0]};base64,{base64.b64encode(p.read_bytes()).decode()}"'
for n, lang in (("INSTALL", "en"), ("INSTALAR", "pt-BR")):
    h = markdown.markdown((R / "docs" / f"{n}.md").read_text("utf-8"), extensions=["tables", "sane_lists"]); h = re.sub(r'src="(images/[^"]+)"', dados, h); h = re.sub(r'href="(INSTAL\w+)\.md"', r'href="\1.html"', h)
    (d / f"{n}.html").write_text(f'<!doctype html><html lang="{lang}"><meta charset="utf-8"><meta name="viewport" content="width=device-width"><title>Rumo + Limiar</title><style>{CSS}</style>{h}</html>', "utf-8")
with zipfile.ZipFile(out / "lucido-installer.zip", "w", zipfile.ZIP_DEFLATED) as z:
    for f in sorted(d.rglob("*")):
        if f.is_file(): z.write(f, f.relative_to(out))
print(out / "lucido-installer.zip")
