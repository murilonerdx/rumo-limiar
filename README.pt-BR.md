# Rumo + Limiar

🇧🇷 **Português** · 🇺🇸 [English](README.md)

![Rumo e Limiar no relógio](docs/images/pt/banner.jpg)

Dois apps para celular Android e relógio com Wear OS, em um projeto só:

- **[Rumo](rumo/README.md), para quando você está acordado:** céu ao vivo, tarô, rituais, bússola, metrô, ponto do trabalho e SOS.
- **[Limiar](android/README.md), para quando você dorme:** treino de sonho lúcido, com sinais no sono REM.

Você instala os dois juntos ou só um. Cada um funciona sem o outro. Os apps e os mostradores seguem o idioma do aparelho: português se ele estiver em português, inglês em qualquer outro caso.

## Instalar

**[Manual passo a passo com imagens](docs/INSTALAR.md)** · [Relógios que funcionam](docs/INSTALAR.md#relógios-e-celulares-que-funcionam)

**⬇️ Baixar direto**

- **[RumoLimiar.exe](https://github.com/murilonerdx/rumo-limiar/raw/main/downloads/RumoLimiar.exe)** (70 MB): programa para Windows que instala tudo. Comece por aqui.
- [lucido-installer.zip](https://github.com/murilonerdx/rumo-limiar/raw/main/downloads/lucido-installer.zip) (37 MB): pacote completo, para instalar à mão
- Só no celular: [Rumo](https://github.com/murilonerdx/rumo-limiar/raw/main/downloads/rumo-phone.apk) (36 MB) · [Limiar](https://github.com/murilonerdx/rumo-limiar/raw/main/downloads/limiar-phone.apk) (6 MB)

Baixe o `RumoLimiar.exe` e abra: ele acha o relógio no Wi-Fi e instala tudo. Para fazer à mão, use o `lucido-installer.zip`. Você precisa de um computador com Windows e de um relógio com Wear OS 3 ou mais novo, como o Galaxy Watch4 em diante. O celular precisa de Android 9 ou mais novo.

## Rumo

![Rumo no relógio](docs/images/pt/rumowatch.jpg)

- Mapa do céu ao vivo, Lua, horas planetárias, 28 mansões lunares e mapa de nascimento, calculados no aparelho
- As 78 cartas do tarô com os desenhos de 1909 e os significados, runas, pêndulo e ritual com vela
- 72 anjos e 72 daemons da Goetia, com o lugar de cada um no céu agora
- Bússola, metrô e comida por perto, ponto do trabalho e SOS com localização criptografada
- Um mostrador com a Lua de agora, os signos e os planetas, e outro de ponteiros que você personaliza

![Rumo no celular](docs/images/pt/rumophone.jpg)

![Rumo Mapa](docs/images/pt/mapa.jpg)

![Combinações do mostrador](docs/images/pt/faces.jpg)

## Limiar

![Limiar no celular e no relógio](docs/images/pt/limiar.png)

- O relógio lê movimento e batimento e estima o REM a cada 30 segundos
- O celular, o fone ou uma máscara opcional com ESP32 dão um sinal suave, que você aprendeu antes de dormir
- Fases do sono, diário de sonhos e testes às cegas para descobrir o que funciona com você
- Cópia criptografada opcional, sem criar conta

> **Segurança.** Som e luz durante o sono podem deixar o sono mais agitado. Não use o Limiar sem orientação profissional se você tem epilepsia, psicose, mania ou dissociação. Não use a luz se você ou um parente próximo já teve epilepsia ou convulsão. Não é um aparelho médico e não garante sonhos lúcidos.

## Pastas

| Pasta | O que tem |
|---|---|
| [`rumo`](rumo/README.md) | Rumo: celular, relógio, dois mostradores e servidor de localização |
| [`android`](android/README.md) | Limiar: celular, relógio e lógica comum |
| [`mask`](mask/README.md) | Máscara de luz opcional: firmware ESP32-C3, peças 3D e ligação |
| `install` | Instalador para Windows dos dois apps e o script que monta o pacote |
| `docs` | Manuais, imagens e [notas de pesquisa](docs/research.md) |
| `detector` | Treino e avaliação do detector de REM |
| `supabase` | Banco de dados da cópia opcional do Limiar |
| `index.html`, `tests` | Primeira versão visual do Limiar, com os testes |

Os documentos técnicos de cada pasta estão em inglês.

Para compilar e configurar as chaves, veja [Build](README.md#build) e [Keys and secrets](README.md#keys-and-secrets). Nenhuma senha ou chave fica neste repositório.

## Situação

- Os testes automáticos passam, os mostradores passam no validador de formato do Google e o firmware da máscara compila.
- Tarô, runas e pêndulo são sorteios. Astrologia, anjos e daemons mostram o que dizem os livros da tradição, sem promessa de resultado.
- **Ainda em teste em aparelhos reais.** Falta verificar: a versão mais nova do Rumo no relógio, uma máscara montada e se o Limiar aumenta os sonhos lúcidos.

## Licença

Copyright 2026 murilonerdx. Livre para uso não comercial, com crédito. **É proibido vender.** Veja [direitos e uso](NOTICE.md) e a [licença](LICENSE.md).
