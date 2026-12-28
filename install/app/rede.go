package main

import (
	"encoding/base64"
	"fmt"
	"html"
	"net"
	"net/http"
	"slices"
	"strings"
	"time"

	qrcode "github.com/skip2/go-qrcode"
	"golang.org/x/net/dns/dnsmessage"
)

type servico struct {
	achado
	parear bool
}

const tPar, tCon = "_adb-tls-pairing._tcp.local.", "_adb-tls-connect._tcp.local."

// procura pergunta à rede local, por mDNS, quem está com a depuração sem fio ligada.
func procura(espera time.Duration) []servico {
	var ms []byte
	{
		b := dnsmessage.NewBuilder(nil, dnsmessage.Header{})
		b.StartQuestions()
		for _, n := range []string{tPar, tCon} {
			b.Question(dnsmessage.Question{Name: dnsmessage.MustNewName(n), Type: dnsmessage.TypePTR, Class: dnsmessage.ClassINET | 1<<15})
		}
		ms, _ = b.Finish()
	}
	var socks []*net.UDPConn
	for _, ip := range meusIPs() {
		if c, err := net.ListenUDP("udp4", &net.UDPAddr{IP: ip}); err == nil {
			c.SetDeadline(time.Now().Add(espera))
			c.WriteToUDP(ms, &net.UDPAddr{IP: net.IPv4(224, 0, 0, 251), Port: 5353})
			socks = append(socks, c)
		}
	}
	saida := make(chan []servico)
	for _, c := range socks {
		go func() {
			defer c.Close()
			var l []servico
			buf := make([]byte, 9000)
			for {
				n, de, err := c.ReadFromUDP(buf)
				if err != nil {
					saida <- l
					return
				}
				l = append(l, leMdns(buf[:n], de.IP)...)
			}
		}()
	}
	var r []servico
	for range socks {
		r = append(r, <-saida...)
	}
	return r
}

// leMdns tira da resposta o nome e a porta. O endereço é o de quem respondeu.
func leMdns(b []byte, de net.IP) (r []servico) {
	var m dnsmessage.Message
	if m.Unpack(b) != nil || !de.IsPrivate() {
		return nil
	}
	for _, x := range slices.Concat(m.Answers, m.Additionals) {
		s, ok := x.Body.(*dnsmessage.SRVResource)
		if !ok {
			continue
		}
		for _, t := range []string{tPar, tCon} {
			if n, ok := strings.CutSuffix(x.Header.Name.String(), "."+t); ok {
				r = append(r, servico{achado{n, fmt.Sprintf("%s:%d", de, s.Port)}, t == tPar})
			}
		}
	}
	return
}
func meusIPs() (l []net.IP) {
	fs, _ := net.Interfaces()
	for _, f := range fs {
		if f.Flags&net.FlagUp == 0 || f.Flags&net.FlagLoopback != 0 {
			continue
		}
		as, _ := f.Addrs()
		for _, a := range as {
			if n, ok := a.(*net.IPNet); ok && n.IP.To4() != nil && n.IP.IsPrivate() {
				l = append(l, n.IP.To4())
			}
		}
	}
	return
}

// ipDaCasa escolhe o endereço que o celular consegue abrir: o mesmo caminho que leva à internet, se for da rede local.
func ipDaCasa() net.IP {
	l := meusIPs()
	if c, err := net.Dial("udp4", "8.8.8.8:53"); err == nil {
		ip := c.LocalAddr().(*net.UDPAddr).IP.To4()
		c.Close()
		if slices.ContainsFunc(l, ip.Equal) {
			return ip
		}
	}
	if len(l) > 0 {
		return l[0]
	}
	return nil
}

// abreQR põe os apps do celular em uma página da rede de casa, com endereço sorteado, só para leitura.
func (m *motor) abreQR(l []string) string {
	m.mu.Lock()
	m.appsDoQR = slices.Clone(l)
	pronto := m.e.QR != ""
	m.mu.Unlock()
	if pronto {
		return ""
	}
	ip := ipDaCasa()
	if ip == nil {
		return "rede"
	}
	o, err := net.Listen("tcp4", net.JoinHostPort(ip.String(), "0"))
	if err != nil {
		return "rede"
	}
	raiz := "/" + segredo()[:8] + "/"
	mux := http.NewServeMux()
	mux.HandleFunc("GET "+raiz+"{$}", func(w http.ResponseWriter, r *http.Request) {
		w.Header().Set("Content-Type", "text/html; charset=utf-8")
		m.mu.Lock()
		l := m.appsDoQR
		m.mu.Unlock()
		fmt.Fprint(w, paginaCelular(l, strings.HasPrefix(strings.ToLower(r.Header.Get("Accept-Language")), "pt")))
	})
	for _, n := range []string{"rumo", "limiar"} {
		mux.HandleFunc("GET "+raiz+n+".apk", func(w http.ResponseWriter, r *http.Request) {
			b, err := apps.ReadFile("apps/" + n + "-phone.apk")
			if err != nil {
				w.WriteHeader(404)
				return
			}
			w.Header().Set("Content-Type", "application/vnd.android.package-archive")
			w.Header().Set("Content-Disposition", `attachment; filename="`+n+`.apk"`)
			w.Header().Set("Content-Length", fmt.Sprint(len(b)))
			if c, err := w.Write(b); err == nil && c == len(b) {
				m.muda(func(e *estado) {
					if !tem(e.Baixados, n) {
						e.Baixados = append(e.Baixados, n)
					}
				})
			}
		})
	}
	m.lan = &http.Server{Handler: mux, ReadHeaderTimeout: 10 * time.Second}
	go m.lan.Serve(o)
	site := "http://" + o.Addr().String() + raiz
	p, err := qrcode.Encode(site, qrcode.Medium, 560)
	if err != nil {
		return "rede"
	}
	m.muda(func(e *estado) { e.Site = site; e.QR = "data:image/png;base64," + base64.StdEncoding.EncodeToString(p) })
	return ""
}
func paginaCelular(l []string, pt bool) string {
	tr := func(a, b string) string {
		if pt {
			return html.EscapeString(a)
		}
		return html.EscapeString(b)
	}
	s := `<!doctype html><meta charset=utf-8><meta name=viewport content="width=device-width,initial-scale=1"><title>Rumo + Limiar</title><style>body{margin:0;padding:28px 22px;background:#0b1028;color:#f2f4ff;font:18px/1.5 system-ui,sans-serif}a{display:block;margin:14px 0;padding:18px;border-radius:18px;background:#f2a65a;color:#1a1208;font-weight:700;font-size:20px;text-align:center;text-decoration:none}li{margin:10px 0}h1{font-size:28px}</style><h1>` + tr("Baixe e instale", "Download and install") + `</h1>`
	for _, x := range [][3]string{{"rumo", "Rumo: céu, tarô e dia a dia", "Rumo: sky, tarot and daily tools"}, {"limiar", "Limiar: sonho lúcido", "Limiar: lucid dreams"}} {
		if tem(l, x[0]) {
			s += `<a href="` + x[0] + `.apk">` + tr(x[1], x[2]) + `</a>`
		}
	}
	s += "<ol>"
	for _, x := range [][2]string{{"Toque em um botão. Se o navegador avisar, toque em Manter ou Fazer download mesmo assim.", "Tap a button. If the browser warns you, tap Keep or Download anyway."}, {"Abra o arquivo baixado e toque em Instalar.", "Open the downloaded file and tap Install."}, {"Se o celular pedir, permita instalar apps deste navegador.", "If the phone asks, allow this browser to install apps."}, {"Samsung bloqueou? Em Configurações > Segurança e privacidade, desligue o Bloqueador automático. Depois ligue de novo.", "Blocked by Samsung? In Settings > Security and privacy, turn off Auto Blocker. Turn it back on afterwards."}} {
		s += "<li>" + tr(x[0], x[1])
	}
	return s + "</ol>"
}
