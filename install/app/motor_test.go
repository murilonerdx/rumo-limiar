package main

import (
	"net"
	"net/http"
	"net/http/httptest"
	"strings"
	"sync/atomic"
	"testing"

	"golang.org/x/net/dns/dnsmessage"
)

func resposta(t *testing.T, nome string, porta uint16) []byte {
	b := dnsmessage.NewBuilder(nil, dnsmessage.Header{Response: true})
	b.StartAnswers()
	if err := b.SRVResource(dnsmessage.ResourceHeader{Name: dnsmessage.MustNewName(nome), Class: dnsmessage.ClassINET}, dnsmessage.SRVResource{Port: porta, Target: dnsmessage.MustNewName("a.local.")}); err != nil {
		t.Fatal(err)
	}
	m, _ := b.Finish()
	return m
}
func TestMdns(t *testing.T) {
	casa := net.IPv4(192, 168, 0, 7)
	r := leMdns(resposta(t, "adb-RF-x."+tPar, 41234), casa)
	if len(r) != 1 || !r[0].parear || r[0].Endereco != "192.168.0.7:41234" || r[0].Nome != "adb-RF-x" {
		t.Fatal(r)
	}
	if r = leMdns(resposta(t, "adb-RF-x."+tCon, 5), casa); len(r) != 1 || r[0].parear {
		t.Fatal(r)
	}
	if leMdns(resposta(t, "impressora._ipp._tcp.local.", 5), casa) != nil || leMdns(resposta(t, "a."+tCon, 5), net.IPv4(8, 8, 8, 8)) != nil || leMdns([]byte("lixo"), casa) != nil {
		t.Fatal("aceitou o que não devia")
	}
	x := linhaMdns.FindAllStringSubmatch("List of discovered mdns services\nadb-RF\t_adb-tls-pairing._tcp\t192.168.0.7:41234\nadb-RF\t_adb-tls-connect._tcp.\t192.168.0.7:37000\n", -1)
	if len(x) != 2 || x[0][2] != "pairing" || x[1][3] != "192.168.0.7:37000" {
		t.Fatal(x)
	}
}
func TestEntradas(t *testing.T) {
	for s, bom := range map[string]bool{"192.168.0.7:41234": true, "10.0.0.2:1": true, "8.8.8.8:5555": false, "192.168.0.7": false, "192.168.0.7:0": false, "-s x": false, "localhost:22": false, "": false} {
		if enderecoBom(s) != bom {
			t.Error(s)
		}
	}
	m := novoMotor(t.TempDir())
	if m.pareia("192.168.0.7:1", "12a456") != "codigo" || m.pareia("x", "123456") != "endereco" || m.instala("nao-existe", []string{"rumo"}) != "sumiu" {
		t.Fatal("entrada ruim passou")
	}
}
func TestPacotes(t *testing.T) {
	r := pacotes(aparelho{Relogio: true}, []string{"rumo", "limiar"})
	c := pacotes(aparelho{}, []string{"rumo", "limiar"})
	if len(r) != 5 || len(c) != 2 || !strings.HasSuffix(c[1].arquivo, "-phone.apk") || r[4].arquivo != "limiar-watch.apk" {
		t.Fatal(r, c)
	}
	if motivo("Failure [INSTALL_FAILED_UPDATE_INCOMPATIBLE: x]") != "assinatura" || motivo("?") != "outro" {
		t.Fatal("motivo")
	}
}
func TestSoAJanelaManda(t *testing.T) {
	var n atomic.Int32
	h := rotas(novoMotor(t.TempDir()), "chave", "127.0.0.1:9", &n)
	pede := func(metodo, url, host string) int {
		r := httptest.NewRequest(metodo, url, strings.NewReader("{}"))
		r.Host = host
		w := httptest.NewRecorder()
		h.ServeHTTP(w, r)
		return w.Code
	}
	if pede("POST", "/instalar", "127.0.0.1:9") != 403 || pede("GET", "/estado?k=x", "127.0.0.1:9") != 403 || pede("POST", "/instalar?k=chave", "site.ruim") != 403 {
		t.Fatal("outro site conseguiu mandar")
	}
	if pede("POST", "/instalar?k=chave", "127.0.0.1:9") != 200 || pede("GET", "/", "127.0.0.1:9") != 200 {
		t.Fatal("a janela não conseguiu mandar")
	}
}
func TestPaginaDoCelular(t *testing.T) {
	m := novoMotor(t.TempDir())
	if e := m.abreQR([]string{"rumo"}); e != "" {
		t.Skip("sem rede local: " + e)
	}
	defer m.lan.Close()
	s := m.retrato().Site
	r, err := http.Get(s)
	if err != nil || r.StatusCode != 200 {
		t.Fatal(err, r)
	}
	if r, _ = http.Get(strings.Join(strings.Split(s, "/")[:3], "/") + "/"); r.StatusCode != 404 {
		t.Fatal("abriu sem o endereço sorteado")
	}
	if p := paginaCelular([]string{"rumo"}, true); !strings.Contains(p, "rumo.apk") || strings.Contains(p, "limiar.apk") {
		t.Fatal(p)
	}
}
