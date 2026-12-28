package main

import (
	"os"
	"os/exec"
	"path/filepath"
	"syscall"
)

func escondido(c *exec.Cmd) {
	c.SysProcAttr = &syscall.SysProcAttr{HideWindow: true, CreationFlags: 0x08000000}
}

// abreJanela usa o Edge, que já vem no Windows, sem barra de endereço. Sem ele, abre o navegador comum.
func abreJanela(url, perfil string) {
	for _, r := range []string{"ProgramFiles(x86)", "ProgramFiles", "LocalAppData"} {
		for _, n := range []string{`Microsoft\Edge\Application\msedge.exe`, `Google\Chrome\Application\chrome.exe`} {
			f := filepath.Join(os.Getenv(r), n)
			if _, err := os.Stat(f); err == nil && exec.Command(f, "--app="+url, "--user-data-dir="+perfil, "--no-first-run", "--no-default-browser-check", "--disable-features=Translate", "--window-size=1000,740").Start() == nil {
				return
			}
		}
	}
	exec.Command("rundll32", "url.dll,FileProtocolHandler", url).Start()
}
