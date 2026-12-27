# Limiar Luz: máscara com luz vermelha

Dois LEDs vermelhos fracos sobre os olhos fechados. Eles acendem e apagam devagar quando o app Limiar acha que você está em sono REM, junto com o som que você treinou.

**Não use** se você ou alguém da família próxima já teve epilepsia ou convulsão, ou se luzes causam enxaqueca ou mal-estar em você. É um protótipo: peça a alguém com prática em eletrônica para conferir antes de ligar.

## Como funciona

1. O relógio mede movimento e batimento.
2. O celular calcula a chance de REM e decide a hora.
3. O celular avisa a caixinha por Bluetooth.
4. A caixinha acende os LEDs: 3 ondas de 2 segundos. O som toca junto.

A caixinha fica na cabeceira. Na máscara só há dois LEDs e fios finos, **sem bateria perto do rosto**.

## Peças

| Peça | Quantidade | Observação |
|---|---|---|
| ESP32-C3 SuperMini | 1 | Com USB-C |
| LED vermelho **difuso** de 5 mm | 2 | Comum, cerca de 620 a 630 nm. Não use os de alto brilho |
| Resistor de 1 kΩ, 1/4 W | 2 | Um por LED. **Nunca ligue sem eles** |
| Botão de toque 12 x 12 mm | 1 | |
| Cabo fino e flexível de 3 vias | 1,5 m | |
| Conector de 3 vias que solta ao puxar | 1 par | Fica perto da máscara |
| Tubo termorretrátil | – | Isola toda emenda |
| Máscara de dormir com conchas | 1 | As conchas afastam o tecido dos olhos |
| Carregador USB de 5 V com selo do Inmetro e cabo USB-C | 1 | |

## Ligação

| De | Para |
|---|---|
| GPIO4 | Resistor de 1 kΩ, depois a perna longa do LED esquerdo |
| GPIO5 | Resistor de 1 kΩ, depois a perna longa do LED direito |
| Perna curta dos dois LEDs | GND |
| GPIO3 | Um lado do botão |
| Outro lado do botão | GND |

Os resistores ficam dentro da caixa. Eles limitam cada LED a cerca de 1,4 mA, menos de um décimo do que ele aguenta. Assim, mesmo com defeito no programa, a luz continua fraca.

A ordem dos pinos muda entre fabricantes. Siga os números impressos na **sua** placa.

## Gravar a placa

**No Windows:** abra `gravar.bat`, conecte a placa e siga a tela.

**Ou pela Arduino IDE**, se quiser mudar o programa:

1. Instale a Arduino IDE. Em **Gerenciador de placas**, instale **esp32 by Espressif Systems**, versão **3.1.1**.
2. Abra `LimiarLuz/LimiarLuz.ino`.
3. Em **Ferramentas**, escolha a placa **ESP32C3 Dev Module** e **USB CDC On Boot: Enabled**.
4. Escolha a porta e clique em **Carregar**. Se não carregar, segure BOOT, toque em RESET e solte BOOT.
5. Abra o **Monitor Serial** em 115200 e toque em RESET. Deve aparecer "Limiar Luz pronta".

## Imprimir

Arquivos em `3d/`. O nome diz quantas cópias (`x2` = duas) e o material: PETG, ou TPU quando indicado. Cerca de 33 g de PETG e 7 g de TPU, sem suportes.

**Meça antes.** O modelo supõe placa de 22,5 x 18 mm sem barras de pinos, botão de 12 x 12 x 7,3 mm e máscara de 3 mm de espessura. **Imprima primeiro um copinho, uma capa e um anel** para conferir o encaixe. No fatiador, confira as letras gravadas na tampa.

Também precisa de: 2 parafusos M3 x 16, 4 pés de borracha de 10 x 2 mm, 1 abraçadeira de 2,5 mm e linha de costura.

## Montar

Modelo e passos ilustrados: https://claude.ai/artifact/6FL2HTGXyn5RTVS5NLNuf5 (aba Build it)

1. **Teste primeiro solto na mesa**, com os LEDs longe dos olhos.
2. Solde os resistores, o botão e o cabo. Isole cada emenda.
3. Monte a placa e o botão na caixa, prenda o cabo com a abraçadeira e feche com os parafusos por baixo.
4. Com a máscara no rosto, marque o centro de cada olho fechado. **Tire a máscara** e faça ali um corte em cruz de 8 mm.
5. Passe o copinho de fora para dentro, coloque o LED por fora e feche com a capa macia. Costure o anel macio por dentro, com os nós para fora.
6. Leve o cabo pela têmpora e **por cima da cabeça**, até a cabeceira. Nunca em volta do pescoço.
7. Ponha o conector a uns 15 cm da máscara, sem trava, cola ou fita. Ele deve soltar com um puxão leve.
8. Antes de dormir, pisque com a máscara: se algo encostar nos cílios ou na pálpebra, não use.

## Usar

1. No app: **Ajustes > Máscara de luz > Procurar a máscara**.
2. De olhos fechados e no escuro, toque em **Testar a luz**. Regule até ser só perceptível.
3. Comece a noite normalmente. No treino, a luz e o som aparecem juntos.
4. O botão da caixa apaga a luz por 8 horas. Outro toque libera.

Se a luz acordar você, conte de manhã: o app baixa o brilho. No escuro total, se 100 ainda for fraco, troque os resistores por 470 Ω, não menos.

## Limites fixos na placa

O app não consegue passar deles:

- 1 onda a cada 2 segundos, sem piscar rápido. A referência de risco para convulsões é de 3 por segundo ou mais.
- No máximo 10 segundos por sinal, com descanso depois.
- Se o Bluetooth cair, a luz apaga.

Esses limites devem reduzir o risco, mas não o eliminam.

## O que foi testado

- **Sim:** o programa compila para a placa; a regra da luz passou em simulação de 3 horas com pedidos ao acaso; o app passou em noites simuladas.
- **Não:** nada foi montado. Falta conferir em peças reais o brilho através da pálpebra, o alcance do Bluetooth, o conforto e o encaixe.

Para repetir o teste da luz: `g++ -O2 -o luz teste/teste.cpp && ./luz`
