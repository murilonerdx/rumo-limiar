//go:build !windows

package main

import "os/exec"

func escondido(c *exec.Cmd)         {}
func abreJanela(url, perfil string) { exec.Command("xdg-open", url).Start() }
