// Stands in for adb when testing the .bat files: a phone and a watch on the network. Writes every call to calls.txt.
package main

import (
	"fmt"
	"os"
	"strings"
)

func main() {
	a := strings.Join(os.Args[1:], " ")
	f, _ := os.OpenFile("calls.txt", os.O_APPEND|os.O_CREATE|os.O_WRONLY, 0o644)
	fmt.Fprintln(f, a)
	f.Close()
	switch {
	case a == "mdns services":
		fmt.Print("List of discovered mdns services\nadb-P\t_adb-tls-connect._tcp\t10.0.0.2:4000\nadb-W\t_adb-tls-connect._tcp\t10.0.0.3:5000\n")
	case strings.HasSuffix(a, "getprop ro.build.characteristics"):
		if strings.Contains(a, "10.0.0.3") {
			fmt.Println("nosdcard,watch")
		} else {
			fmt.Println("phone")
		}
	case strings.Contains(a, "DEBUG_SURFACE"):
		fmt.Println("Broadcast completed: result=1")
	case strings.Contains(a, " install "):
		fmt.Println("Success")
	}
}
