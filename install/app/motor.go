package main

import (
	"archive/zip"
	"bytes"
	"context"
	"fmt"
	"io"
	"net"
	"net/http"
	"os"
	"os/exec"
	"path"
	"path/filepath"
	"regexp"
	"runtime"
	"slices"
	"strconv"
	"strings"
	"sync"
	"sync/atomic"
	"time"
)

type aparelho struct {
	Serie   string `json:"serie"`
	Modelo  string `json:"modelo"`
	Relogio bool   `json:"relogio"`
	SDK     int    `json:"sdk"`
	numero  string
}
type achado struct {
	Nome     string `json:"nome"`
	Endereco string `json:"endereco"`
}
type item struct {
	App    string `json:"app"`
	Estado string `json:"estado"` // fila, indo, ok, erro, pulado
	Erro   string `json:"erro"`
}
type trabalho struct {
	Serie string `json:"serie"`
	Itens []item `json:"itens"`
	Fim   bool   `json:"fim"`
}
type estado struct {
	Ferramenta string               `json:"ferramenta"` // baixando, ok, erro
	Porcento   int                  `json:"porcento"`
	Aceitar    bool                 `json:"aceitar"` // há um celular no cabo esperando o "Permitir depuração"
	Aparelhos  []aparelho           `json:"aparelhos"`
	Parear     []achado             `json:"parear"`
	Conectar   []achado             `json:"conectar"`
	Trabalhos  map[string]*trabalho `json:"trabalhos"`
	QR         string               `json:"qr"`
	Site       string               `json:"site"`
	Baixados   []string             `json:"baixados"`
}
type motor struct {
	mu       trava
	e        estado
	pasta    string
	sair     chan struct{}
	umaVez   sync.Once
	vista    atomic.Bool
	conhece  map[string]aparelho
	tentado  map[string]time.Time
	baixando atomic.Bool
	pareando atomic.Bool
	lan      *http.Server
	appsDoQR []string
}

const porta = "5038" // servidor adb só deste programa, para não brigar com outro que já exista

func novoMotor(p string) *motor {
	return &motor{pasta: p, sair: make(chan struct{}), conhece: map[string]aparelho{}, tentado: map[string]time.Time{}, e: estado{Ferramenta: "baixando", Trabalhos: map[string]*trabalho{}, Aparelhos: []aparelho{}, Parear: []achado{}, Conectar: []achado{}, Baixados: []string{}}}
}
func (m *motor) retrato() estado {
	m.mu.Lock()
	defer m.mu.Unlock()
	c := m.e
	c.Trabalhos = map[string]*trabalho{}
	for k, v := range m.e.Trabalhos {
		t := *v
		t.Itens = slices.Clone(v.Itens)
		c.Trabalhos[k] = &t
	}
	c.Baixados = slices.Clone(m.e.Baixados)
	return c
}
func (m *motor) muda(f func(e *estado)) { m.mu.Lock(); f(&m.e); m.mu.Unlock() }
func (m *motor) ocupado() bool {
	m.mu.Lock()
	defer m.mu.Unlock()
	for _, t := range m.e.Trabalhos {
		if !t.Fim {
			return true
		}
	}
	return m.baixando.Load()
}

// ---- adb, a ferramenta oficial do Google ----

func (m *motor) adbArquivo() string {
	if a := os.Getenv("RUMO_ADB"); a != "" {
		return a
	}
	if runtime.GOOS == "windows" {
		return filepath.Join(m.pasta, "platform-tools", "adb.exe")
	}
	return filepath.Join(m.pasta, "platform-tools", "adb")
}
func (m *motor) adb(d time.Duration, a ...string) (string, error) {
	ctx, fim := context.WithTimeout(context.Background(), d)
	defer fim()
	c := exec.CommandContext(ctx, m.adbArquivo(), append([]string{"-P", porta}, a...)...)
	c.Env = append(os.Environ(), "ADB_MDNS_OPENSCREEN=1", "ADB_MDNS_AUTO_CONNECT=adb-tls-connect")
	c.WaitDelay = time.Second // o servidor do adb herda a saída e pode segurar a leitura
	escondido(c)
	b, err := c.CombinedOutput()
	if err != nil && ctx.Err() == nil && c.ProcessState != nil && c.ProcessState.Success() {
		err = nil
	}
	return string(b), err
}

const google = "https://dl.google.com/android/repository/platform-tools-latest-"

func (m *motor) ferramenta() {
	if !m.baixando.CompareAndSwap(false, true) {
		return
	}
	defer m.baixando.Store(false)
	m.muda(func(e *estado) { e.Ferramenta = "baixando"; e.Porcento = 0 })
	ok := func() bool {
		s, err := m.adb(20*time.Second, "version")
		return err == nil && strings.Contains(s, "Android Debug Bridge")
	}
	if !ok() {
		if err := m.baixa(google + runtime.GOOS + ".zip"); err != nil || !ok() {
			m.muda(func(e *estado) { e.Ferramenta = "erro" })
			return
		}
	}
	m.adb(30*time.Second, "start-server")
	m.muda(func(e *estado) { e.Ferramenta = "ok"; e.Porcento = 100 })
}

type conta struct {
	n, total int64
	f        func(int)
}

func (c *conta) Write(b []byte) (int, error) {
	c.n += int64(len(b))
	if c.total > 0 {
		c.f(int(c.n * 100 / c.total))
	}
	return len(b), nil
}
func (m *motor) baixa(url string) error {
	c := http.Client{Timeout: 10 * time.Minute}
	r, err := c.Get(url)
	if err != nil {
		return err
	}
	defer r.Body.Close()
	if r.StatusCode != 200 {
		return fmt.Errorf("http %d", r.StatusCode)
	}
	var b bytes.Buffer
	if _, err = io.Copy(io.MultiWriter(&b, &conta{total: r.ContentLength, f: func(p int) { m.muda(func(e *estado) { e.Porcento = p }) }}), io.LimitReader(r.Body, 100<<20)); err != nil {
		return err
	}
	z, err := zip.NewReader(bytes.NewReader(b.Bytes()), int64(b.Len()))
	if err != nil {
		return err
	}
	d := filepath.Join(m.pasta, "platform-tools")
	os.MkdirAll(d, 0o755)
	for _, f := range z.File { // só o necessário, sempre pelo nome final: nada sai desta pasta
		n := path.Base(f.Name)
		if !tem([]string{"adb", "adb.exe", "AdbWinApi.dll", "AdbWinUsbApi.dll", "NOTICE.txt"}, n) {
			continue
		}
		o, err := f.Open()
		if err != nil {
			return err
		}
		x, err := io.ReadAll(o)
		o.Close()
		if err != nil {
			return err
		}
		if err = os.WriteFile(filepath.Join(d, n), x, 0o755); err != nil {
			return err
		}
	}
	return nil
}

// ---- achar os aparelhos ----

var linhaMdns = regexp.MustCompile(`(?m)^(\S+)\s+_adb-tls-(pairing|connect)\._tcp\.?\s+(\d+\.\d+\.\d+\.\d+:\d+)`)

func (m *motor) vigia() {
	for {
		select {
		case <-m.sair:
			return
		case <-time.After(1500 * time.Millisecond):
		}
		if m.retrato().Ferramenta == "ok" && !m.pareando.Load() {
			m.olha()
		}
	}
}
func (m *motor) olha() {
	par, con := map[string]achado{}, map[string]achado{}
	// Duas formas de procurar na rede: a do próprio adb e a nossa. Se uma falhar, a outra resolve.
	s, _ := m.adb(8*time.Second, "mdns", "services")
	for _, x := range linhaMdns.FindAllStringSubmatch(s, -1) {
		if x[2] == "pairing" {
			par[x[3]] = achado{x[1], x[3]}
		} else {
			con[x[3]] = achado{x[1], x[3]}
		}
	}
	for _, x := range procura(700 * time.Millisecond) {
		if x.parear {
			par[x.Endereco] = x.achado
		} else {
			con[x.Endereco] = x.achado
		}
	}
	for end := range con {
		if time.Since(m.tentado[end]) > 8*time.Second {
			m.tentado[end] = time.Now()
			m.adb(6*time.Second, "connect", end)
		}
	}
	s, _ = m.adb(8*time.Second, "devices")
	aceitar := false
	lista := []aparelho{}
	visto := map[string]bool{}
	for _, l := range strings.Split(s, "\n") {
		c := strings.Fields(l)
		if len(c) < 2 {
			continue
		}
		rede := strings.Contains(c[0], ":") || strings.Contains(c[0], "_adb-tls")
		if c[1] == "unauthorized" && !rede {
			aceitar = true
		}
		if c[1] != "device" {
			delete(m.conhece, c[0])
			continue
		}
		a, ok := m.conhece[c[0]]
		if !ok {
			p, err := m.adb(8*time.Second, "-s", c[0], "shell", "getprop ro.build.characteristics; echo '|'; getprop ro.product.manufacturer; echo '|'; getprop ro.product.model; echo '|'; getprop ro.build.version.sdk; echo '|'; getprop ro.serialno")
			q := strings.Split(p, "|")
			if err != nil || len(q) != 5 {
				continue
			}
			for i := range q {
				q[i] = strings.TrimSpace(q[i])
			}
			sdk, _ := strconv.Atoi(q[3])
			a = aparelho{Serie: c[0], Modelo: strings.TrimSpace(marca(q[1]) + " " + q[2]), Relogio: strings.Contains(q[0], "watch"), SDK: sdk, numero: q[4]}
			if a.numero == "" {
				a.numero = c[0]
			}
			m.conhece[c[0]] = a
		}
		if !visto[a.numero] { // o mesmo aparelho pode aparecer por dois caminhos
			visto[a.numero] = true
			lista = append(lista, a)
		}
	}
	m.muda(func(e *estado) {
		e.Parear = ordena(par)
		e.Conectar = ordena(con)
		e.Aparelhos = lista
		e.Aceitar = aceitar
	})
}
func marca(s string) string {
	if s == "" {
		return ""
	}
	return strings.ToUpper(s[:1]) + s[1:]
}
func ordena(x map[string]achado) []achado {
	l := []achado{}
	for _, v := range x {
		l = append(l, v)
	}
	slices.SortFunc(l, func(a, b achado) int { return strings.Compare(a.Endereco, b.Endereco) })
	return l
}

var seis = regexp.MustCompile(`^\d{6}$`)

func enderecoBom(s string) bool {
	h, p, err := net.SplitHostPort(s)
	if err != nil {
		return false
	}
	n, err := strconv.Atoi(p)
	ip := net.ParseIP(h)
	return err == nil && n > 0 && n < 65536 && ip != nil && ip.To4() != nil && ip.IsPrivate()
}
func (m *motor) pareia(end, cod string) string {
	if !seis.MatchString(cod) {
		return "codigo"
	}
	if !enderecoBom(end) {
		return "endereco"
	}
	m.pareando.Store(true)
	defer m.pareando.Store(false)
	s, err := m.adb(40*time.Second, "pair", end, cod)
	if err != nil || !strings.Contains(s, "Successfully paired") {
		return "pareou"
	}
	m.muda(func(e *estado) { e.Parear = []achado{} })
	return ""
}
func (m *motor) conecta(end string) string {
	if !enderecoBom(end) {
		return "endereco"
	}
	s, err := m.adb(20*time.Second, "connect", end)
	if err != nil || !strings.Contains(s, "connected to") {
		return "conectou"
	}
	return ""
}

// ---- instalar ----

type pacote struct{ nome, app, arquivo string }

func pacotes(a aparelho, l []string) []pacote {
	r := []pacote{}
	if tem(l, "rumo") {
		if a.Relogio {
			r = append(r, pacote{"rumo", "app.rumo", "rumo-watch.apk"}, pacote{"mapa", "", "rumo-mapa.apk"}, pacote{"ponteiros", "", "rumo-ponteiros.apk"}, pacote{"digital", "", "rumo-face.apk"})
		} else {
			r = append(r, pacote{"rumo", "app.rumo", "rumo-phone.apk"})
		}
	}
	if tem(l, "limiar") {
		r = append(r, pacote{"limiar", "app.limiar", map[bool]string{true: "limiar-watch.apk", false: "limiar-phone.apk"}[a.Relogio]})
	}
	return r
}
func (m *motor) acha(serie string) (aparelho, bool) {
	for _, a := range m.retrato().Aparelhos {
		if a.Serie == serie {
			return a, true
		}
	}
	return aparelho{}, false
}
func (m *motor) instala(serie string, l []string) string {
	a, ok := m.acha(serie)
	if !ok {
		return "sumiu"
	}
	p := pacotes(a, l)
	if len(p) == 0 {
		return "nada"
	}
	t := &trabalho{Serie: serie}
	for _, x := range p {
		t.Itens = append(t.Itens, item{App: x.nome, Estado: "fila"})
	}
	ocupado := false
	m.muda(func(e *estado) {
		if v := e.Trabalhos[serie]; v != nil && !v.Fim {
			ocupado = true
		} else {
			e.Trabalhos[serie] = t
		}
	})
	if ocupado {
		return ""
	}
	go func() {
		for i, x := range p {
			marca := func(s, er string) { m.muda(func(*estado) { t.Itens[i].Estado = s; t.Itens[i].Erro = er }) }
			if x.app == "" && a.SDK < 33 { // mostradores pedem Wear OS 4
				marca("pulado", "antigo")
				continue
			}
			marca("indo", "")
			f, err := m.solta(x.arquivo)
			if err != nil {
				marca("erro", "arquivo")
				continue
			}
			s, err := m.adb(8*time.Minute, "-s", serie, "install", "-r", f)
			if err != nil || !strings.Contains(s, "Success") {
				marca("erro", motivo(s))
				continue
			}
			if a.Relogio && x.app == "app.rumo" {
				m.adb(10*time.Second, "-s", serie, "shell", "pm", "grant", x.app, "android.permission.ACCESS_FINE_LOCATION")
			}
			if a.Relogio && x.app == "app.limiar" {
				m.adb(10*time.Second, "-s", serie, "shell", "pm", "grant", x.app, "android.permission.BODY_SENSORS")
			}
			if !a.Relogio && x.app == "app.limiar" {
				m.adb(10*time.Second, "-s", serie, "shell", "dumpsys", "deviceidle", "whitelist", "+app.limiar")
			}
			marca("ok", "")
		}
		m.muda(func(*estado) { t.Fim = true })
	}()
	return ""
}

// motivo troca a mensagem técnica por um código que a tela explica.
func motivo(s string) string {
	for _, x := range [][2]string{{"UPDATE_INCOMPATIBLE", "assinatura"}, {"VERSION_DOWNGRADE", "novo"}, {"INSUFFICIENT_STORAGE", "espaco"}, {"not enough space", "espaco"}, {"OLDER_SDK", "antigo"}, {"USER_RESTRICTED", "recusado"}, {"VERIFICATION_FAILURE", "recusado"}, {"ABORTED", "recusado"}, {"not found", "caiu"}, {"offline", "caiu"}, {"closed", "caiu"}} {
		if strings.Contains(s, x[0]) {
			return x[1]
		}
	}
	return "outro"
}

// solta grava o APK embutido no disco, para o adb conseguir ler.
func (m *motor) solta(n string) (string, error) {
	b, err := apps.ReadFile("apps/" + n)
	if err != nil {
		return "", err
	}
	f := filepath.Join(m.pasta, n)
	return f, os.WriteFile(f, b, 0o644)
}
func (m *motor) abreApp(serie string, l []string) string {
	a, ok := m.acha(serie)
	if !ok {
		return "sumiu"
	}
	for _, p := range pacotes(a, l) {
		if p.app != "" {
			m.adb(10*time.Second, "-s", serie, "shell", "input", "keyevent", "KEYCODE_WAKEUP")
			m.adb(15*time.Second, "-s", serie, "shell", "monkey", "-p", p.app, "1")
			return ""
		}
	}
	return "nada"
}

// poeMostrador troca a tela da hora pelo Rumo Mapa, que acabou de ser instalado.
func (m *motor) poeMostrador(serie string) string {
	a, ok := m.acha(serie)
	if !ok || !a.Relogio {
		return "sumiu"
	}
	s, err := m.adb(20*time.Second, "-s", serie, "shell", "am", "broadcast", "-a", "com.google.android.wearable.app.DEBUG_SURFACE", "--es", "operation", "set-watchface", "--es", "watchFaceId", "app.rumo.mapa")
	if err != nil || !strings.Contains(s, "Broadcast completed") {
		return "mostrador"
	}
	return ""
}
func (m *motor) fecha() {
	if m.lan != nil {
		m.lan.Close()
	}
	if m.retrato().Ferramenta == "ok" {
		m.adb(5*time.Second, "disconnect")
		m.adb(5*time.Second, "kill-server")
	}
	for _, n := range []string{"rumo-watch", "rumo-phone", "rumo-face", "rumo-ponteiros", "rumo-mapa", "limiar-watch", "limiar-phone"} {
		os.Remove(filepath.Join(m.pasta, n+".apk"))
	}
	os.RemoveAll(filepath.Join(m.pasta, "janela"))
}
