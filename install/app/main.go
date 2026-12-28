// Installer for Rumo and Limiar. One Windows program that finds the watch on the Wi-Fi, pairs, connects and installs.
// The screen is a local web page, opened in its own window. Nothing here listens outside this computer, except the
// page with the phone apps, and only after the person chooses the QR code.
package main

import (
	"crypto/rand"
	"embed"
	"encoding/hex"
	"encoding/json"
	"fmt"
	"io/fs"
	"net"
	"net/http"
	"os"
	"os/signal"
	"path/filepath"
	"strings"
	"sync"
	"sync/atomic"
	"time"
)

//go:embed web
var web embed.FS

//go:embed all:apps
var apps embed.FS

func segredo() string { b := make([]byte, 16); rand.Read(b); return hex.EncodeToString(b) }

func main() {
	pasta := os.Getenv("RUMO_PASTA")
	if pasta == "" {
		c, err := os.UserCacheDir()
		if err != nil {
			c = os.TempDir()
		}
		pasta = filepath.Join(c, "RumoLimiar")
	}
	os.MkdirAll(pasta, 0o755)
	m := novoMotor(pasta)
	l, err := net.Listen("tcp", "127.0.0.1:0")
	if err != nil {
		os.Exit(1)
	}
	chave := segredo()
	base := fmt.Sprintf("http://%s/", l.Addr())
	var telas atomic.Int32
	go http.Serve(l, rotas(m, chave, l.Addr().String(), &telas))
	go m.ferramenta()
	go m.vigia()
	url := base + "?k=" + chave
	if os.Getenv("RUMO_SEM_JANELA") != "" {
		fmt.Println(url)
	} else {
		abreJanela(url, filepath.Join(pasta, "janela"))
	}
	parar := make(chan os.Signal, 1)
	signal.Notify(parar, os.Interrupt)
	// Fecha sozinho quando a janela some, mas nunca no meio de uma instalação.
	inicio, sem := time.Now(), 0
	for {
		select {
		case <-parar:
			m.fecha()
			return
		case <-m.sair:
			time.Sleep(300 * time.Millisecond)
			m.fecha()
			return
		case <-time.After(time.Second):
			if telas.Load() > 0 || m.ocupado() {
				sem = 0
			} else {
				sem++
			}
			if (telas.Load() == 0 && time.Since(inicio) > 2*time.Minute || m.vista.Load()) && sem > 10 {
				m.fecha()
				return
			}
		}
	}
}

func rotas(m *motor, chave, host string, telas *atomic.Int32) http.Handler {
	mux := http.NewServeMux()
	sub, _ := fs.Sub(web, "web")
	mux.Handle("GET /", http.FileServerFS(sub))
	mux.HandleFunc("GET /estado", func(w http.ResponseWriter, r *http.Request) {
		w.Header().Set("Content-Type", "text/event-stream")
		telas.Add(1)
		m.vista.Store(true)
		defer telas.Add(-1)
		ultimo := ""
		for i := 0; ; i++ {
			b, _ := json.Marshal(m.retrato())
			if s := string(b); s != ultimo || i%20 == 0 {
				ultimo = s
				if _, err := fmt.Fprintf(w, "data: %s\n\n", s); err != nil {
					return
				}
				w.(http.Flusher).Flush()
			}
			select {
			case <-r.Context().Done():
				return
			case <-time.After(250 * time.Millisecond):
			}
		}
	})
	acao := func(nome string, f func(p pedido) string) {
		mux.HandleFunc("POST /"+nome, func(w http.ResponseWriter, r *http.Request) {
			var p pedido
			if json.NewDecoder(http.MaxBytesReader(w, r.Body, 4096)).Decode(&p) != nil {
				w.WriteHeader(400)
				return
			}
			json.NewEncoder(w).Encode(map[string]string{"erro": f(p)})
		})
	}
	acao("ferramenta", func(pedido) string { go m.ferramenta(); return "" })
	acao("qr", func(p pedido) string { return m.abreQR(p.Apps) })
	acao("parear", func(p pedido) string { return m.pareia(p.Endereco, p.Codigo) })
	acao("conectar", func(p pedido) string { return m.conecta(p.Endereco) })
	acao("instalar", func(p pedido) string { return m.instala(p.Serie, p.Apps) })
	acao("abrir", func(p pedido) string { return m.abreApp(p.Serie, p.Apps) })
	acao("mostrador", func(p pedido) string { return m.poeMostrador(p.Serie) })
	acao("sair", func(pedido) string { m.umaVez.Do(func() { close(m.sair) }); return "" })
	return http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		// Só a janela deste programa fala com ele: outro site aberto no navegador não tem a chave.
		if r.Host != host || (r.Method == "POST" || r.URL.Path == "/estado") && r.URL.Query().Get("k") != chave {
			w.WriteHeader(403)
			return
		}
		w.Header().Set("Cache-Control", "no-store")
		w.Header().Set("Referrer-Policy", "no-referrer")
		w.Header().Set("X-Frame-Options", "DENY")
		mux.ServeHTTP(w, r)
	})
}

type pedido struct {
	Apps                    []string
	Endereco, Codigo, Serie string
}

func tem(l []string, s string) bool {
	for _, x := range l {
		if strings.EqualFold(x, s) {
			return true
		}
	}
	return false
}

type trava = sync.Mutex
