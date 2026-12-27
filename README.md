# Limiar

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
node testes/flash.js lugar:ponte  # o mesmo para um cenário (campo, riacho, montanha, casa, floresta, lago, ponte, ilha)
node testes/cenarios.js pasta # cenários: roteiros, resposta lacrada, relato, mapa
node testes/sessao.js 30     # sessão completa acelerada 30 vezes (1 = tempo real)
node testes/fumaca.js pasta  # capturas de cada cena
```
