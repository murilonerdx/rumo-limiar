// Confere os limites da luz sem a placa: g++ -O2 -o /tmp/luz teste.cpp && /tmp/luz
#include <cstdio>
#include <cstdlib>
#include "../LimiarLuz/luz.h"
static int erros = 0;
#define CERTO(x) do { if (!(x)) { printf("FALHOU: %s (linha %d)\n", #x, __LINE__); erros++; } } while (0)

int main() {
  { Luz l(100); CERTO(l.nivel(0) == 0); CERTO(!l.pedir(0, 0, 3)); CERTO(!l.pedir(0, 50, 0)); }
  { // forma: começa e termina no escuro, pico no meio, nunca passa do pedido
    Luz l(100); CERTO(l.pedir(1000, 50, 3)); float pico = 0;
    for (uint32_t t = 1000; t < 7000; t += 5) { float v = l.nivel(t); pico = fmaxf(pico, v); CERTO(v >= 0 && v <= 0.2501f); }
    CERTO(fabsf(pico - 0.25f) < 0.001f); CERTO(l.nivel(3000) < 0.001f); CERTO(l.nivel(7000) == 0); CERTO(!l.ativa());
  }
  { // descanso e teto
    Luz l(30); CERTO(l.pedir(0, 100, 200)); float pico = 0; uint32_t aceso = 0;
    for (uint32_t t = 0; t < 20000; t += 5) { float v = l.nivel(t); pico = fmaxf(pico, v); if (l.ativa()) aceso = t; }
    CERTO(pico <= 0.0901f); CERTO(aceso < PULSO_MS * PULSOS_MAXIMO);
    Luz m(100); m.pedir(0, 50, 1); CERTO(!m.pedir(500, 50, 1)); m.nivel(2000); CERTO(!m.pedir(3000, 50, 1)); CERTO(m.pedir(8001, 50, 1));
  }
  { // botão bloqueia 8 h e libera no segundo toque; apagar é suave
    Luz l(100); l.pedir(0, 100, 5); float a = l.nivel(1000); l.botao(1000); float b = l.nivel(1005); CERTO(b > a * .95f); CERTO(l.nivel(1500) == 0);
    CERTO(!l.pedir(60000, 50, 1)); CERTO(l.pedir(1000 + BLOQUEIO_MS, 50, 1));
    Luz m(100); m.botao(0); m.botao(100); CERTO(m.pedir(200, 50, 1));
  }
  { // o contador de tempo da placa dá a volta em 49 dias
    uint32_t t0 = 0xFFFFFFFFu - 900; Luz l(100); CERTO(l.pedir(t0, 100, 1)); CERTO(l.nivel(t0 + 1000) > .99f); CERTO(l.nivel(t0 + 2000) == 0);
  }
  { // abuso: pedidos ao acaso por 3 h, com botão e parada. Nunca 3 clarões por segundo, nunca salto brusco
    srand(7); Luz l(100); float antes = 0, maior = 0; bool subindo = false; uint32_t picos[4] = {0}; int n = 0; bool rapido = false;
    for (uint32_t t = 0; t < 3u * 3600000u; t += 5) {
      int r = rand() % 4000; if (r < 40) l.pedir(t, rand() % 256, rand() % 256); else if (r == 50) l.parar(t); else if (r == 60 && rand() % 9 == 0) l.botao(t);
      float v = l.nivel(t); maior = fmaxf(maior, fabsf(v - antes));
      if (v > antes) subindo = true; else if (v < antes && subindo) { subindo = false; if (n >= 1 && t - picos[(n - 1) % 4] < 1000) rapido = true; picos[n++ % 4] = t; }
      antes = v;
    }
    printf("clarões em 3 h: %d, maior salto em 5 ms: %.4f\n", n, maior); CERTO(!rapido); CERTO(n > 100); CERTO(maior < 0.02f);
  }
  printf(erros ? "%d ERROS\n" : "TUDO CERTO\n", erros); return erros != 0;
}
