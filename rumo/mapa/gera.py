"""Writes the watch face definition. Run from this folder: python3 gera.py

The Moon and the planets are worked out by the face itself, so they show even without the Rumo app.
Only the planetary hour and the lunar mansion come from the app; without it, the day's planet and the date show.
"""
import re
from pathlib import Path
# Same helpers as the analog face, without its last part, which writes files.
exec(Path("../ponteiros/gera.py").read_text().split("xml = f'''")[0])
# Days since 2026-01-01 00:00 UTC. The clock only gives local time, so 3 hours are added (Brasilia).
# Elsewhere the Moon may be off by up to about 8 degrees; the planets barely change.
DIA = "(([YEAR] - 2026) * 365 + floor(([YEAR] - 2025) / 4) + [DAY_OF_YEAR] + [HOUR_0_23] / 24)"
D0 = 9496.5 - 1 + 3 / 24 # What to add to get days since J2000.
def linha(a0, passo): return f"({(a0 + passo * D0) % 360:.3f} + {passo:.6f} * {DIA})"
def sen(x): return f"sin(rad({x}))"
def cosseno(x): return f"cos(rad({x}))"
# Mean longitude, yearly rate, perihelion, eccentricity and distance (JPL approximate elements).
ORBITA = {"mercurio": (252.2503, 149472.67411, 77.4578, .205636, .387099), "venus": (181.9791, 58517.81539, 131.6025, .006777, .723336), "marte": (355.4466, 19140.30268, 336.0564, .0934, 1.52371), "jupiter": (34.3964, 3034.74613, 14.7285, .048386, 5.202887), "saturno": (49.9542, 1222.49362, 92.5989, .053862, 9.536676)}
def anomalia(p): l, s, w, e, a = ORBITA[p]; return linha(l - w, s / 36525)
# Small terms are kept only where they change the drawing: Mercury and Mars have stretched orbits.
def helio(p): l, s, w, e, a = ORBITA[p]; m = anomalia(p); return f"({linha(l, s / 36525)} + {2 * e * 57.29578:.3f} * {sen(m)}" + (f" + {1.25 * e * e * 57.29578:.3f} * {sen(f'2 * {m}')}" if e > .09 else "") + ")"
def dist(p): e, a = ORBITA[p][3:]; return f"({a * (1 + e * e / 2):.4f} - {a * e:.4f} * {cosseno(anomalia(p))})" if e > .09 else f"{a:.4f}"
MSOL = linha(357.5291, .98560028)
SOL = f"({linha(280.4665, .98564736)} + 1.915 * {sen(MSOL)})"
MLUA = linha(134.9634, 13.06499295); FASE = linha(297.8502, 12.19074912)
LUA = f"({linha(218.3165, 13.17639648)} + (6.2888 * {sen(MLUA)}) + (1.274 * {sen(f'(2 * {FASE}) - {MLUA}')}) + (0.6583 * {sen(f'2 * {FASE}')}) + (0.2136 * {sen(f'2 * {MLUA}')}) - (0.1851 * {sen(MSOL)}))"
def elonga(p): d = f"({helio(p)} - {SOL})"; r = dist(p); return f"deg(atan(({r} * {sen(d)}) / (1 + ({r} * {cosseno(d)}))))"
def fora(p): d = f"({helio(p)} - {SOL})"; return f"({helio(p)} - deg(atan({sen(d)} / ({dist(p)} + {cosseno(d)}))))"
# Mercury and Venus are kept 10 degrees away from the Sun on the dial, so the symbols do not cover each other.
def perto(p): e = elonga(p); return f"({SOL} + (abs({e}) >= 10 ? {e} : ({e} >= 0 ? 10 : -10)))"
LON = {"saturno": fora("saturno"), "jupiter": fora("jupiter"), "marte": fora("marte"), "venus": perto("venus"), "mercurio": perto("mercurio"), "sol": SOL, "lua": LUA}
R, TAM = 175, 34 # Orbit of the symbols and their size.
def astro(n): # Aries starts at 9 o'clock and the signs run counterclockwise, as in a chart.
    g = f"(270 - {LON[n]})"
    return f'<Group name="astro_{n}" x="0" y="0" width="450" height="450" pivotX="0.5" pivotY="0.5"><Transform target="angle" value="{g.replace(">", "&gt;")}"/><PartImage x="{225 - TAM // 2}" y="{225 - R - TAM // 2}" width="{TAM}" height="{TAM}" pivotX="0.5" pivotY="0.5"><Transform target="angle" value="{f"(0 - {g})".replace(">", "&gt;")}"/><Image resource="astro_{n}"/></PartImage></Group>'
# The first range that matches wins, from last to first.
def faixas(exp, inicio, itens): n = range(len(itens) - 1, 0, -1); return "<Condition><Expressions>" + "".join(f'<Expression name="f{i}"><![CDATA[{exp} >= {inicio(i)}]]></Expression>' for i in n) + "</Expressions>" + "".join(f'<Compare expression="f{i}">{itens[i]}</Compare>' for i in n) + f"<Default>{itens[0]}</Default></Condition>"
IDADE = f"(({(297.8502 + 12.19074912 * D0) % 360 / 12.19074912:.4f} + {DIA}) % 29.530588)" # Days since new moon.
luas = faixas(IDADE, lambda i: i - .5, [img(f"lua{i % 29:02d}", 181, 106, 88, 88) for i in range(30)])
C = 84; ESQ, DIR, BAIXO = (101, 183), (265, 183), (183, 265)
DISCO = f'<PartDraw x="0" y="0" width="{C}" height="{C}"><Ellipse x="1" y="1" width="{C - 2}" height="{C - 2}"><Fill color="#FF0A0F26"/><Stroke color="#FF2B345C" thickness="1.5"/></Ellipse></PartDraw>'
def escreve(y, h, tam, cor, exp, peso="MEDIUM", modelo="%s", x=4): return f'<PartText x="{x}" y="{y}" width="{C - 2 * x}" height="{h}"><Text align="CENTER" ellipsis="TRUE"><Font family="SYNC_TO_DEVICE" size="{tam}" weight="{peso}" color="{cor}"><Template>{modelo}<Parameter expression="{exp}"/></Template></Font></Text></PartText>'
def base(n, pos, dentro): return f'<Group name="{n}" x="{pos[0]}" y="{pos[1]}" width="{C}" height="{C}"><Variant mode="AMBIENT" target="alpha" value="0"/>{DISCO}{dentro}</Group>'
SEMANA = ["sol", "lua", "marte", "mercurio", "jupiter", "venus", "saturno"] # Sunday first.
regente = faixas("[DAY_OF_WEEK]", lambda i: i + 1, [img(f"astro_{n}", 23, 9, 38, 38) for n in SEMANA])
signo = faixas(f"({LUA} % 360)", lambda i: i * 30, [img(f"signo{i:02d}", 26, 8, 32, 32) for i in range(12)])
ILUMINADA = f"round(50 - (50 * {cosseno(f'{LUA} - {SOL}')}))"
bases = base("dia", ESQ, regente + escreve(48, 24, 18, CLARO, "[DAY_OF_WEEK_S]")) + base("lua_agora", DIR, signo + escreve(42, 28, 22, CLARO, ILUMINADA, modelo="%s%%")) + base("data", BAIXO, escreve(10, 38, 32, CLARO, "[DAY]") + escreve(47, 24, 18, FRACO, "[MONTH_S]"))
def caixa(i, nome, pos, prov):
    dois = escreve(12, 34, 27, CLARO, "[COMPLICATION.TEXT]") + escreve(46, 24, 17, FRACO, "[COMPLICATION.TITLE]", "NORMAL", x=6)
    desenho = f'<PartImage x="24" y="9" width="36" height="36" tintColor="{T}"><Image resource="[COMPLICATION.MONOCHROMATIC_IMAGE]"/></PartImage>'
    # The planet symbol is easier to read than its name, so the hour shows the symbol and when it ends.
    curto = DISCO + se("[COMPLICATION.TITLE] != null", se("[COMPLICATION.MONOCHROMATIC_IMAGE] != null", desenho + escreve(47, 24, 17, CLARO, "[COMPLICATION.TITLE]"), dois) if i == 1 else dois, se("[COMPLICATION.MONOCHROMATIC_IMAGE] != null", desenho + escreve(46, 26, 21, CLARO, "[COMPLICATION.TEXT]"), escreve(26, 34, 26, CLARO, "[COMPLICATION.TEXT]")))
    arco = lambda cor, fim, tr="": f'<PartDraw x="0" y="0" width="{C}" height="{C}"><Arc centerX="42" centerY="42" width="74" height="74" startAngle="0" endAngle="{fim}"><Stroke color="{cor}" thickness="5" cap="ROUND"/>{tr}</Arc></PartDraw>'
    medida = DISCO + arco("#FF2B345C", 360) + arco(T, 1, '<Transform target="endAngle" value="360 * ([COMPLICATION.RANGED_VALUE_VALUE] - [COMPLICATION.RANGED_VALUE_MIN]) / ([COMPLICATION.RANGED_VALUE_MAX] - [COMPLICATION.RANGED_VALUE_MIN])"/>') + escreve(26, 32, 24, CLARO, "[COMPLICATION.TEXT]", x=10)
    padrao = f'primaryProvider="app.rumo/app.rumo.{prov}" primaryProviderType="SHORT_TEXT" ' if prov else ""
    return f'''<ComplicationSlot x="{pos[0]}" y="{pos[1]}" width="{C}" height="{C}" slotId="{i}" displayName="{nome}" supportedTypes="SHORT_TEXT RANGED_VALUE EMPTY" isCustomizable="TRUE">
            <DefaultProviderPolicy {padrao}defaultSystemProvider="EMPTY" defaultSystemProviderType="EMPTY"/><BoundingOval x="0" y="0" width="{C}" height="{C}"/><Variant mode="AMBIENT" target="alpha" value="0"/>
            <Complication type="SHORT_TEXT">{curto}</Complication><Complication type="RANGED_VALUE">{medida}</Complication>
        </ComplicationSlot>'''
xml = f'''<?xml version="1.0" encoding="utf-8"?>
<!-- Generated by gera.py -->
<WatchFace width="450" height="450">
    <Metadata key="CLOCK_TYPE" value="ANALOG"/>
    <Metadata key="PREVIEW_TIME" value="10:08:36"/>
    <UserConfigurations>
        <ColorConfiguration id="tema" displayName="cor" defaultValue="0">{"".join(f'<ColorOption id="{i}" displayName="cor{i}" colors="{c}"/>' for i, c in enumerate(CORES))}</ColorConfiguration>
        {lista("ponteiros", "ponteiros", 3)}
        {lista("marcas", "marcas", 2)}
        <BooleanConfiguration id="segundos" displayName="segundos" defaultValue="TRUE"/>
    </UserConfigurations>
    <Scene backgroundColor="#FF000000">
        {img("ceu", amb=0)}
        <Group name="astros" x="0" y="0" width="450" height="450"><Variant mode="AMBIENT" target="alpha" value="0"/>{"".join(astro(n) for n in LON)}</Group>
        {escolha("marcas", [img("numeros", amb=130), img("romanos", amb=130)])}
        <Group name="lua" x="0" y="0" width="450" height="450"><Variant mode="AMBIENT" target="alpha" value="110"/>{luas}</Group>
        {bases}
        {caixa(1, "esquerda", ESQ, "DadoHora")}
        {caixa(2, "direita", DIR, None)}
        {caixa(3, "baixo", BAIXO, "DadoMansao")}
        {escolha("ponteiros", [relogio(k) for k in range(3)])}
        <BooleanConfiguration id="segundos"><BooleanOption id="TRUE">{segundo}</BooleanOption></BooleanConfiguration>
    </Scene>
</WatchFace>
'''
if __name__ == "__main__":
    Path("src/main/res/raw/watchface.xml").write_text(xml)
    usa = set(re.findall(r'displayName="(\w+)"', xml))
    for p, app, n in (("values", "Rumo Mapa", ("Numbers", "Roman")), ("values-pt", None, ("Números", "Romanos"))):
        s = Path(f"../ponteiros/src/main/res/{p}/textos.xml").read_text(); d = {m[1]: m[2] for m in re.finditer(r'<string name="(\w+)">([^<]*)</string>', s) if m[1] in usa}; d["marcas0"], d["marcas1"] = n
        Path(f"src/main/res/{p}/textos.xml").write_text("<resources>" + (f'<string name="app">{app}</string>' if app else "") + "".join(f'<string name="{k}">{v}</string>' for k, v in d.items()) + "</resources>\n")
