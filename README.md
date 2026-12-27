# Limiar

O projeto tem duas partes:

- **`android/`**: app de celular e de relógio Wear OS. Treino de olhos fechados e sinais sonoros quando o relógio estima sono REM.
- **`mascara/`**: máscara opcional com luz vermelha lenta (ESP32-C3), comandada pelo app. Ligação, peças e limites em `mascara/LEIA-ME.md`.
- **`index.html`**: versão visual, com cenários, diário e teste de cartas.

## App Android

```
cd android && gradle :nucleo:test :celular:testReleaseUnitTest :relogio:testReleaseUnitTest
gradle :celular:assembleRelease :relogio:assembleRelease
```

Precisa do Android SDK 35. Os passos de instalação estão em `android/instalar/LEIA-ME.txt`.
A chave `android/limiar.keystore` é só para uso pessoal. Troque-a antes de publicar o app ou abrir o repositório.

O detector foi treinado em 31 noites do conjunto [sleep-accel](https://physionet.org/content/sleep-accel/1.0.0/) (Walch e colegas, licença ODC-By). Para refazer:

```
pip install numpy scikit-learn
python detector/baixar.py dados && python detector/treinar.py dados
python detector/fases.py dados   # modelo das fases do resumo da manhã
python detector/sessoes.py dados # mede a hora de acordar na madrugada e o detector no cochilo
python detector/exigencia.py dados   # corte do detector aprendido com cada pessoa
python detector/ciclo.py dados       # tentativa que não melhorou o detector
python detector/pessoal.py hipnogramas  # o horário do REM se repete? Usa os SC4*Hypnogram.edf do Sleep-EDF
python detector/poder.py         # quantas noites o teste pessoal precisa
node detector/lugares.js   # leva os cenários do index.html para o app
```

`treinar.py` grava `modelo_rem.txt` e `noite_teste.csv`. Copie os dois para `android/nucleo/src/main/resources` e `src/test/resources`.

## Versão visual

Treino audiovisual de sonho lúcido e projeção, em um único arquivo: `index.html`.
Sem dependências e sem servidor. Os dados ficam no navegador.

No celular, sirva por HTTPS. Sem isso, o navegador pode não manter a tela ligada nem liberar o sensor de movimento.

O conceito foi revisto contra a pesquisa em [docs/pesquisa.md](docs/pesquisa.md).

## Testes

Precisam de Node e Playwright.

```
node testes/regras.js        # roteiro, segurança, diário, cartas, plantão noturno
node testes/audio.js         # frequências, duração, picos e silêncio final
node testes/flash.js fogo    # flashes na sessão inteira (eter, ar, fogo, agua, terra, controle)
node testes/flash.js lugar:ponte  # o mesmo para um cenário (os nomes estão em `CENARIOS`)
node testes/cenarios.js pasta # cenários: roteiros, resposta lacrada, relato, mapa
node testes/sessao.js 30     # sessão completa acelerada 30 vezes (1 = tempo real)
node testes/fumaca.js pasta  # capturas de cada cena
```

## Cópia na nuvem
Opcional e desligada por padrão. O celular cifra noites, diário e ajustes (AES-256-GCM) com um código de recuperação que só a pessoa tem. Os áudios não vão.

- `supabase/limiar.sql`: as duas tabelas e as cinco funções no Supabase. Tudo começa com `limiar_`, porque o projeto é dividido com outros apps. Ninguém acessa as tabelas direto.
- `supabase/testar.sh`: confere o SQL num Postgres temporário.
- `android/nucleo/.../Cofre.kt` cifra; `android/celular/.../Nuvem.kt` sincroniza.
- `LIMIAR_NUVEM=1 gradle :celular:testReleaseUnitTest --tests '*NuvemTest*'`: testa na nuvem de verdade e apaga o que criou.
- Limites: 10 MB por pessoa, 100 MB no total e 100 cópias novas por dia. Eles protegem o espaço dos outros apps.

## Envio anônimo para melhorar o detector
Opcional, separado da cópia e desligado por padrão. Manda só números de noites com fases do Samsung Health, sem data nem texto. O servidor recusa qualquer texto.

- `supabase/doacoes.sql`: a tabela e as funções `limiar_doa` e `limiar_desfaz`. Limites: 400 noites por pessoa, 500 por dia e 50 MB.
- `python detector/doacoes.py noites.csv dados`: mede o detector nas noites enviadas. Com 10 pessoas ou mais, treina outro e diz se vale trocar. O modo de exportar está no começo do arquivo. Não guarde o arquivo exportado no repositório.
