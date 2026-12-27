// Everything you may want to change is here.
#pragma once

// ESP32-C3 SuperMini pins. Avoid 2, 8 and 9: they decide how the board boots.
#define PINO_ESQUERDO 4
#define PINO_DIREITO 5
#define PINO_BOTAO 3     // between the pin and GND

// Highest brightness the board accepts, 1 to 100, even if the app asks for more.
#define BRILHO_MAXIMO 100

// Bluetooth name.
#define NOME "Limiar Light"
