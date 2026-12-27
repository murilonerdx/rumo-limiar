// A regra da luz, sem nada da placa, para poder ser testada no computador (teste/teste.cpp).
#pragma once
#include <math.h>
#include <stdint.h>

// Limites fixos de segurança. O app não consegue passar deles.
// O consenso sobre convulsões por luz trata 3 clarões por segundo como risco. Aqui é 1 a cada 2 segundos.
const uint32_t PULSO_MS = 2000;      // sobe em 1 s, desce em 1 s
const uint8_t PULSOS_MAXIMO = 5;     // 10 s de luz por sinal
const uint32_t DESCANSO_MS = 2000;   // escuro obrigatório depois de cada sinal
const uint32_t BLOQUEIO_MS = 8UL * 3600UL * 1000UL;  // botão: 8 h sem luz

class Luz {
 public:
  explicit Luz(uint8_t teto) : teto_(teto > 100 ? 100 : teto) {}

  // Pede um sinal. Devolve false se a luz está bloqueada, em uso ou em descanso.
  bool pedir(uint32_t agora, uint8_t brilho, uint8_t pulsos) {
    nivel(agora);  // encerra o que já acabou
    if (bloqueada(agora) || ativa_ || brilho == 0 || pulsos == 0) return false;
    if (descansa_ && agora - fim_ < DESCANSO_MS) return false;
    pico_ = (brilho > teto_ ? teto_ : brilho) / 100.0f;
    dura_ = PULSO_MS * (pulsos > PULSOS_MAXIMO ? PULSOS_MAXIMO : pulsos);
    inicio_ = agora;
    ativa_ = true;
    saindo_ = false;
    return true;
  }

  // Apaga em meio segundo, sem corte brusco.
  void parar(uint32_t agora) {
    if (!ativa_ || saindo_) return;
    resto_ = nivel(agora);
    saindo_ = true;
    saida_ = agora;
  }

  // Botão da caixa: apaga e bloqueia. Tocar de novo libera.
  void botao(uint32_t agora) {
    if (bloqueada(agora)) { bloqueio_ = false; return; }
    parar(agora);
    bloqueio_ = true;
    desde_ = agora;
  }
  bool bloqueada(uint32_t agora) {
    if (bloqueio_ && agora - desde_ >= BLOQUEIO_MS) bloqueio_ = false;
    return bloqueio_;
  }
  bool ativa() const { return ativa_; }

  // Luz agora, de 0 a 1, já com a curva do olho: a subida parece uniforme.
  float nivel(uint32_t agora) {
    if (!ativa_) return 0;
    if (saindo_) {
      uint32_t t = agora - saida_;
      if (t >= 500) { acabar(agora); return 0; }
      return resto_ * (1 - t / 500.0f);
    }
    uint32_t t = agora - inicio_;
    if (t >= dura_) { acabar(agora); return 0; }
    float onda = (1 - cosf(2 * 3.14159265f * (t % PULSO_MS) / PULSO_MS)) / 2;
    return pico_ * pico_ * onda * onda;
  }

 private:
  void acabar(uint32_t agora) { ativa_ = false; saindo_ = false; fim_ = agora; descansa_ = true; }
  uint8_t teto_;
  bool ativa_ = false, saindo_ = false, descansa_ = false, bloqueio_ = false;
  uint32_t inicio_ = 0, dura_ = 0, fim_ = 0, saida_ = 0, desde_ = 0;
  float pico_ = 0, resto_ = 0;
};
