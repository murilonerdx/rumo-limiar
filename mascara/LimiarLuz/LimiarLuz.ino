// Limiar Luz: acende dois LEDs vermelhos, devagar, quando o app Limiar pede por Bluetooth.
// Placa: ESP32-C3 SuperMini. Pacote esp32 3.1.1. Ferramentas > USB CDC On Boot: Enabled.
#include <BLE2902.h>
#include <BLEDevice.h>
#include <BLEServer.h>
#include "config.h"
#include "luz.h"

// Os mesmos códigos estão no app, em Mascara.kt.
#define SERVICO "6c696d69-6172-4c75-7a00-000000000001"
#define PEDIDO  "6c696d69-6172-4c75-7a00-000000000002"  // [1, brilho, pulsos] acende; [0] apaga
#define ESTADO  "6c696d69-6172-4c75-7a00-000000000003"  // [versão, 0 pronta | 1 acesa | 2 bloqueada]

const uint32_t PWM_HZ = 5000;  // rápido demais para o olho ver
const uint8_t PWM_BITS = 13;

Luz luz(BRILHO_MAXIMO);
BLECharacteristic* estado = nullptr;
portMUX_TYPE trava = portMUX_INITIALIZER_UNLOCKED;
volatile bool conectado = false, anunciar = false, apagar = false;
volatile uint8_t pedido[3] = {0, 0, 0};
volatile bool chegou = false;

class Conexao : public BLEServerCallbacks {
  void onConnect(BLEServer*) override { conectado = true; }
  void onDisconnect(BLEServer*) override { conectado = false; apagar = true; anunciar = true; }
};
class Pedido : public BLECharacteristicCallbacks {
  void onWrite(BLECharacteristic* c) override {
    size_t n = c->getLength();
    uint8_t* d = c->getData();
    if (n < 1) return;
    portENTER_CRITICAL(&trava);
    if (d[0] == 0) { apagar = true; chegou = false; }
    else if (d[0] == 1 && n >= 3) { pedido[1] = d[1]; pedido[2] = d[2]; chegou = true; }
    portEXIT_CRITICAL(&trava);
  }
};

void escrever(float nivel) {
  uint32_t v = (uint32_t)(nivel * ((1 << PWM_BITS) - 1) + 0.5f);
  ledcWrite(PINO_ESQUERDO, v);
  ledcWrite(PINO_DIREITO, v);
}

void setup() {
  Serial.begin(115200);
  pinMode(PINO_BOTAO, INPUT_PULLUP);
  bool a = ledcAttach(PINO_ESQUERDO, PWM_HZ, PWM_BITS);
  bool b = ledcAttach(PINO_DIREITO, PWM_HZ, PWM_BITS);
  escrever(0);
  if (!a || !b) Serial.println("ERRO: não consegui controlar os LEDs. Confira os pinos em config.h.");
  if (digitalRead(PINO_BOTAO) == LOW) Serial.println("AVISO: o botão já está apertado. Confira se os fios dele não estão em curto.");

  BLEDevice::init(NOME);
  BLEServer* s = BLEDevice::createServer();
  if (!s) { Serial.println("ERRO: o Bluetooth não iniciou. Confira se a placa escolhida é ESP32C3 Dev Module."); return; }
  s->setCallbacks(new Conexao());
  BLEService* v = s->createService(SERVICO);
  v->createCharacteristic(PEDIDO, BLECharacteristic::PROPERTY_WRITE)->setCallbacks(new Pedido());
  estado = v->createCharacteristic(ESTADO, BLECharacteristic::PROPERTY_READ | BLECharacteristic::PROPERTY_NOTIFY);
  estado->addDescriptor(new BLE2902());
  uint8_t inicial[2] = {1, 0};
  estado->setValue(inicial, 2);
  v->start();
  BLEAdvertising* p = BLEDevice::getAdvertising();
  p->addServiceUUID(SERVICO);
  p->setScanResponse(true);  // o nome vai na resposta, porque não cabe junto do código
  BLEDevice::startAdvertising();
  Serial.println("Limiar Luz pronta. No app: Ajustes > Máscara de luz.");
}

void loop() {
  uint32_t agora = millis();

  // Botão com filtro de 40 ms.
  static bool antes = HIGH, firme = HIGH;
  static uint32_t mudou = 0;
  bool le = digitalRead(PINO_BOTAO);
  if (le != antes) { antes = le; mudou = agora; }
  if (agora - mudou > 40 && le != firme) {
    firme = le;
    if (firme == LOW) { luz.botao(agora); Serial.println(luz.bloqueada(agora) ? "Luz bloqueada pelo botão." : "Luz liberada."); }
  }

  uint8_t brilho = 0, pulsos = 0;
  bool para, tem;
  portENTER_CRITICAL(&trava);
  para = apagar; apagar = false;
  tem = chegou; chegou = false; brilho = pedido[1]; pulsos = pedido[2];
  portEXIT_CRITICAL(&trava);
  if (para) luz.parar(agora);
  if (tem && !luz.pedir(agora, brilho, pulsos)) Serial.println("Pedido recusado: bloqueada, acesa ou em descanso.");
  escrever(luz.nivel(agora));

  static uint8_t dito = 0;
  uint8_t e = luz.bloqueada(agora) ? 2 : luz.ativa() ? 1 : 0;
  if (e != dito && estado) {
    dito = e;
    uint8_t v[2] = {1, e};
    estado->setValue(v, 2);
    if (conectado) estado->notify();
  }
  static uint32_t quando = 0;
  if (anunciar) { anunciar = false; quando = agora | 1; }
  if (quando && agora - quando > 500) { quando = 0; BLEDevice::startAdvertising(); }
  delay(5);
}
