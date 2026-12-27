// The light rule, free of board code, so it can be tested on a computer (test/test.cpp).
#pragma once
#include <math.h>
#include <stdint.h>

// Fixed safety limits. The app cannot exceed them.
// The consensus on light-triggered seizures treats 3 flashes per second as a risk. Here it is 1 every 2 seconds.
const uint32_t PULSO_MS = 2000;      // 1 s up, 1 s down
const uint8_t PULSOS_MAXIMO = 5;     // 10 s of light per cue
const uint32_t DESCANSO_MS = 2000;   // mandatory dark time after each cue
const uint32_t BLOQUEIO_MS = 8UL * 3600UL * 1000UL;  // button: 8 h without light

class Luz {
 public:
  explicit Luz(uint8_t teto) : teto_(teto > 100 ? 100 : teto) {}

  // Requests a cue. Returns false if the light is locked, in use or resting.
  bool pedir(uint32_t agora, uint8_t brilho, uint8_t pulsos) {
    nivel(agora);  // closes what has already ended
    if (bloqueada(agora) || ativa_ || brilho == 0 || pulsos == 0) return false;
    if (descansa_ && agora - fim_ < DESCANSO_MS) return false;
    pico_ = (brilho > teto_ ? teto_ : brilho) / 100.0f;
    dura_ = PULSO_MS * (pulsos > PULSOS_MAXIMO ? PULSOS_MAXIMO : pulsos);
    inicio_ = agora;
    ativa_ = true;
    saindo_ = false;
    return true;
  }

  // Fades out in half a second, without a sharp cut.
  void parar(uint32_t agora) {
    if (!ativa_ || saindo_) return;
    resto_ = nivel(agora);
    saindo_ = true;
    saida_ = agora;
  }

  // Box button: turns off and locks. Pressing again unlocks.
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

  // Light now, 0 to 1, already with the eye curve: the rise looks even.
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
