// Tudo o que você pode querer mudar está aqui.
#pragma once

// Pinos da ESP32-C3 SuperMini. Evite 2, 8 e 9: eles decidem como a placa liga.
#define PINO_ESQUERDO 4
#define PINO_DIREITO 5
#define PINO_BOTAO 3     // entre o pino e o GND

// Brilho mais alto que a placa aceita, de 1 a 100, mesmo que o app peça mais.
#define BRILHO_MAXIMO 100

// Nome que aparece na busca do app.
#define NOME "Limiar Luz"
