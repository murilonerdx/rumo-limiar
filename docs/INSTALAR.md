# Como instalar e configurar

🇧🇷 **Português** · 🇺🇸 [Read in English](INSTALL.md)

Este manual instala e configura o **Rumo** (céu, tarô, rituais e dia a dia) e o **Limiar** (sonho lúcido) no celular e no relógio. Leva uns 15 minutos. As imagens dos menus do sistema são ilustrações: os nomes podem mudar um pouco de um aparelho para outro.

**⬇️ Baixar direto**

- **[RumoLimiar.exe](https://github.com/murilonerdx/rumo-limiar/raw/main/downloads/RumoLimiar.exe)** (70 MB): programa para Windows que instala tudo. Comece por aqui.
- [lucido-installer.zip](https://github.com/murilonerdx/rumo-limiar/raw/main/downloads/lucido-installer.zip) (37 MB): pacote completo, para instalar à mão
- Só no celular: [Rumo](https://github.com/murilonerdx/rumo-limiar/raw/main/downloads/rumo-phone.apk) (36 MB) · [Limiar](https://github.com/murilonerdx/rumo-limiar/raw/main/downloads/limiar-phone.apk) (6 MB)

**Nesta página**

- [Relógios e celulares que funcionam](#relógios-e-celulares-que-funcionam)
- Instalar: **[jeito fácil, com o programa](#jeito-fácil-o-programa-para-windows)** ou à mão: [celular](#1-prepare-o-celular), [relógio](#2-prepare-o-relógio), [instalador](#3-abra-o-instalador), [mostrador](#7-escolha-o-mostrador)
- Configurar: [idioma](#8-idioma), [Rumo no celular](#9-configure-o-rumo-no-celular), [Rumo no relógio](#10-configure-o-rumo-no-relógio), [Limiar](#11-configure-o-limiar)
- [Comandos prontos para o relógio](#comandos-prontos-para-o-relógio): atualizar, trocar o mostrador, ver e gravar a tela
- [Se der errado](#se-der-errado), [sem computador](#sem-computador), [atualizar e desinstalar](#atualizar-e-desinstalar)

## Relógios e celulares que funcionam

O relógio precisa ter **Wear OS 3 ou mais novo**. Os mostradores precisam de **Wear OS 4 ou mais novo**.

| Marca | Modelos | Apps | Mostradores |
|---|---|---|---|
| Samsung | Galaxy Watch4, 5, 6, 7, 8 e 9, com as versões Classic e Pro; Watch FE; Watch Ultra e Ultra2 | sim | sim, com o sistema atualizado |
| Google | Pixel Watch 1, 2, 3, 4 e 5 | sim | sim, com o sistema atualizado |
| OnePlus | Watch 2, 2R e 3 | sim | sim |
| Xiaomi | Watch 2 e Watch 2 Pro | sim | com Wear OS 4 ou mais novo |
| Mobvoi | TicWatch Pro 5, Pro 5 Enduro e Atlas | sim | com Wear OS 4 ou mais novo |
| Outras | qualquer relógio com Wear OS 3 ou mais novo | sim | com Wear OS 4 ou mais novo |

A tabela segue a versão do sistema. A instalação foi feita de verdade em um **Galaxy Watch4**. Nos outros modelos o app deve funcionar, mas ainda não testamos.

**Não funcionam:** Apple Watch, Galaxy Watch3 e anteriores (Tizen), Galaxy Fit, Amazfit, Huawei, Garmin, Redmi Watch e Mi Band.

**Como ver a versão:** no relógio, **Configurações > Sobre o relógio > Informações do software > Versão do Wear OS**. No Pixel Watch, **Configurações > Sistema > Sobre > Versões**.

**Celular:** Android 9 ou mais novo, de qualquer marca. iPhone não funciona.

| Função | O que o relógio precisa ter |
|---|---|
| Céu, Lua, tarô, rituais, ponto do trabalho | nada especial |
| Bússola e Apontar para o céu | sensor de bússola |
| SOS sem o celular por perto | internet própria: Wi-Fi ou chip |
| Limiar | sensor de batimentos |

Para instalar, você também precisa de um computador com **Windows**, um cabo USB que passe dados e o relógio no **mesmo Wi-Fi** do computador.

> **Antes de usar o Limiar:** som e luz durante o sono podem deixar o sono mais agitado. Não use sem orientação profissional se você tem epilepsia, psicose, mania ou dissociação. Não dirija logo depois de uma sessão ou de uma noite ruim. O app não é um aparelho médico e não garante sonhos lúcidos.

## Jeito fácil: o programa para Windows

O `RumoLimiar.exe` acha o relógio no Wi-Fi, descobre o endereço e a porta e instala tudo. Você só digita os 6 números que o relógio mostra. O celular, o relógio e o computador precisam estar no **mesmo Wi-Fi**, e o computador precisa de Windows 10 ou mais novo e internet.

### Passo 1: abra o programa

Baixe o [RumoLimiar.exe](https://github.com/murilonerdx/rumo-limiar/raw/main/downloads/RumoLimiar.exe) e abra. Se o Windows mostrar **O Windows protegeu o computador**, clique em **Mais informações > Executar assim mesmo**. O aviso aparece porque o programa é novo e não tem assinatura paga.

### Passo 2: escolha o que instalar

![Tela para escolher Rumo e Limiar](images/pt/program-choose.jpg)

Deixe marcado o que você quer e clique em **Começar**. O botão no canto troca o idioma.

### Passo 3: celular

![Tela com o código QR para o celular](images/pt/program-phone.jpg)

1. Se o Windows perguntar sobre o firewall, permita em **redes privadas**.
2. Abra a câmera do celular, aponte para o código QR do programa e toque no link.
3. Baixe os apps, abra cada arquivo e toque em **Instalar**. Se o celular pedir, permita instalar apps do navegador.
4. No computador, clique em **Já instalei no celular**.

O código da imagem está borrado de propósito: use o que aparece no seu programa. Se preferir o cabo, ligue a Depuração USB e conecte o celular: ele aparece sozinho na tela.

### Passo 4: prepare o relógio

![Tela com os 3 passos do relógio](images/pt/program-watch.jpg)

1. Em **Configurações > Sobre o relógio > Informações do software**, toque 7 vezes em **Versão do software**.
2. Volte, abra **Opções do desenvolvedor** e ligue **Depuração ADB** e **Depuração sem fio**.
3. Dentro de **Depuração sem fio**, toque em **Parear novo dispositivo** e deixe essa tela aberta.

### Passo 5: digite o código

![Tela que pede o código de 6 números](images/pt/program.jpg)

O programa mostra **Achei o relógio**. Digite os 6 números que estão no relógio e clique em **Conectar**. Se o código não for aceito, abra **Parear novo dispositivo** de novo: o número muda toda vez.

### Passo 6: espere instalar

![Tela com o andamento da instalação](images/pt/program-install.jpg)

A instalação começa sozinha e pode levar alguns minutos. Deixe o relógio perto e com a tela acesa. Se algo falhar, a tela diz o motivo e mostra **Tentar de novo**.

### Passo 7: termine

![Tela final](images/pt/program-done.jpg)

Desligue a depuração no relógio, para segurança e para poupar bateria. Depois siga para [Escolha o mostrador](#7-escolha-o-mostrador).

### Se o programa não achar o relógio

- Confira se o relógio está no mesmo Wi-Fi do computador, e não em rede de convidados.
- Desligue a VPN do computador e deixe aberta a tela **Parear novo dispositivo**.
- Clique em **Não encontra o relógio?** e digite o endereço e o código que o relógio mostra.
- Se ainda assim não der, faça à mão, pelos passos 1 a 6 abaixo.

### Como o programa funciona

- Os apps já vêm dentro dele. Na primeira vez, ele baixa do Google a ferramenta oficial `adb` e guarda em `%LocalAppData%\RumoLimiar`.
- Ele procura na rede só aparelhos com a depuração sem fio ligada, e nada é instalado sem o seu código ou o seu clique.
- O código QR abre uma página dentro da sua rede, só enquanto o programa está aberto.
- Nenhum dado seu é enviado. Ao fechar, ele encerra tudo que abriu. Para remover, apague o programa e a pasta acima.

## 1. Prepare o celular

![Bloqueador automático desligado, 7 toques em Número de compilação e Depuração USB ligada](images/pt/phone.png)

1. **Configurações > Segurança e privacidade > Bloqueador automático:** desligue. Se o seu celular não tem essa opção, siga em frente.
2. **Configurações > Sobre o telefone > Informações do software:** toque 7 vezes em **Número de compilação**.
3. **Configurações > Opções do desenvolvedor:** ligue a **Depuração USB**.

## 2. Prepare o relógio

![7 toques em Versão do software, Depuração ADB e Depuração sem fio ligadas](images/pt/watch.png)

1. **Configurações > Sobre o relógio > Informações do software:** toque 7 vezes em **Versão do software**. No Pixel Watch: **Configurações > Sistema > Sobre > Versões**, 7 toques em **Número da versão**.
2. **Configurações > Opções do desenvolvedor:** ligue a **Depuração ADB**.
3. Na mesma tela, abra **Depuração sem fio** e ligue.

## 3. Abra o instalador

![Pasta extraída com instalar.bat e a pergunta sobre o que instalar](images/pt/start.png)

1. Baixe o [lucido-installer.zip](https://github.com/murilonerdx/rumo-limiar/raw/main/downloads/lucido-installer.zip).
2. Clique com o botão direito no ZIP e escolha **Extrair tudo**.
3. Abra `instalar.bat`. Se o Windows avisar, clique em **Mais informações** e **Executar assim mesmo**.
4. Digite **1** para instalar os dois, **2** só para o Rumo ou **3** só para o Limiar.

Na primeira vez, ele baixa a ferramenta oficial do Google para falar com os aparelhos.

## 4. Instale no celular

1. Ligue o celular ao computador com o cabo.
2. No celular, aceite **Permitir depuração USB**.
3. Aperte **Enter** no computador e espere **[OK] Celular pronto**.

Para pular o celular, digite **S**.

## 5. Pareie o relógio

![Código e endereço no relógio, digitados no computador](images/pt/pair.png)

1. No relógio, em **Depuração sem fio**, toque em **Parear novo dispositivo**.
2. No computador, digite o endereço com a porta e aperte Enter.
3. Digite o código de 6 números.

Já pareou este relógio com este computador? Digite **P**.

## 6. Instale no relógio

![A tela anterior do relógio mostra outra porta](images/pt/connect.png)

1. Volte **uma tela** no relógio.
2. Digite o endereço que aparece ali. **A porta é outra**, e este é o erro mais comum.
3. Espere **[OK] Relógio pronto**.

## 7. Escolha o mostrador

![Segurar o mostrador, escolher Rumo Ponteiros e personalizar](images/pt/face.jpg)

**Atenção:** o app Rumo e o mostrador são coisas diferentes. O app abre e depois o relógio volta para a tela da hora. O mostrador é a própria tela da hora, e precisa ser escolhido uma vez.

![Rumo Mapa, com o mapa astral ao vivo](images/pt/mapa.jpg)

O **Rumo Mapa** mostra no fundo o mapa astral de agora, com os planetas no lugar certo, e em cima a Lua, a hora planetária, o signo da Lua e a mansão lunar. Tocar em cada parte abre a página dela no app. A Lua e os planetas o próprio mostrador calcula, mesmo sem o app. A hora planetária e a mansão vêm do app Rumo no relógio; sem ele, aparecem o planeta do dia e a data.

O ícone pequeno no alto e o ponto laranja na esquerda são avisos do próprio relógio: modo Não perturbe e notificação não lida.

1. Aperte o botão de cima para voltar à tela da hora.
2. Segure o dedo na tela, deslize até o fim e toque em **Adicionar**.
3. Em **Baixados**, escolha **Rumo Mapa**.

O programa para Windows também troca para você, no botão **Usar o mostrador com mapa astral** da última tela.

Prefere outro? Escolha **Rumo Ponteiros**. Para mudar cor, fundo, ponteiros, números e círculos, segure de novo e toque em **Personalizar**. O mostrador digital se chama **Rumo**.

## 8. Idioma

![A mesma tela em português e em inglês](images/pt/language.jpg)

Os apps seguem o idioma do aparelho. Em português, tudo aparece em português. Em qualquer outro idioma, tudo aparece em inglês. Não há botão dentro do app.

- **Celular:** Configurações > Gerenciamento geral > Idioma. Coloque o idioma desejado em primeiro lugar.
- **Relógio Samsung:** ele segue o idioma do celular. Para mudar só nele, procure **Idioma** em Configurações > Geral.
- **Pixel Watch:** Configurações > Sistema > Idioma, ou siga o idioma do celular.

Se o texto não mudar na hora, feche o app e abra de novo.

## 9. Configure o Rumo no celular

![Primeira vez, Ajustes e Nascimento no celular](images/pt/setup-phone.jpg)

1. **Primeira vez:** escreva seu nome, se quiser, escolha uma cor e seu horário de trabalho e toque em **Começar**.
2. **Localização:** toque em **Permitir**. Ela serve para calcular o céu do lugar onde você está. Sem permissão, escolha a cidade em **Ajustes > Local > Escolher uma cidade**.
3. **Tela inicial:** em **Ajustes > Ferramentas da tela inicial**, ligue o que você usa. A seta muda a ordem, que vale também no relógio.
4. **Seu mapa:** em **Céu > Nascimento**, informe data, hora e cidade. A hora errada muda o ascendente.
5. **Astrologia:** em Ajustes, escolha **Tradicional**, **Tropical** ou **Sideral**. Marque também os planetas de que você quer aviso.
6. **Avisos:** em Ajustes, ligue os de ponto, Lua, rituais e eclipses. Toque em **Permitir na hora exata** se o botão aparecer.
7. **Tarô e ritual:** na tela inicial, toque em **Ritual com cartas**, **Tarô**, **Anjos** ou **Daemons**.
8. **Proteção (opcional):** em **Agora > Proteger meu celular**, ligue a proteção e guarde o código fora do celular. Quem tem o código vê onde ele está, então dê só a quem você confia. Ela não chama a polícia.

## 10. Configure o Rumo no relógio

![Menu, Ajustes e cartão da hora planetária no relógio](images/pt/setup-watch.jpg)

1. **Abra o Rumo** no relógio e aceite a localização e os avisos. O relógio também recebe a localização do celular por Bluetooth e usa a mais nova.
2. **Menu:** toque no centro da tela inicial. Toque de novo no centro para passar por **Céu**, **Práticas** e **Dia a dia**.
3. **Páginas:** deslize para cima e para baixo, ou gire a borda.
4. **Ajustes:** no menu, toque em **Ajustes**. Ali ficam zodíaco, nascimento, horário de trabalho, avisos, rituais, local, ferramentas e cor.
5. **Quem manda:** o relógio copia os ajustes do celular até você mudar algo no próprio relógio. Depois disso ele guarda os dele, mas continua recebendo a localização.
6. **Tarô:** **Práticas > Oráculo**. Em um ritual com tiragem livre no celular, a carta tirada no relógio aparece lá sozinha.
7. **Cartões:** na tela da hora, deslize para o lado até o fim, toque em **Adicionar** e escolha os do Rumo, como hora planetária e Lua.
8. **Dados no mostrador:** segure a tela da hora, toque em **Personalizar** e escolha o que cada círculo mostra. A hora planetária, a fase da Lua e a mansão lunar aparecem na lista.
9. **SOS (opcional):** **Ajustes > SOS > Ativar o SOS**. Em perigo, segure o botão SOS por 2 segundos. Ele envia sua posição para quem tem o código e não chama a polícia: para isso, ligue 190.

## 11. Configure o Limiar

Teste de dia, antes da primeira noite.

1. Conecte o fone, se for usar.
2. No celular, toque em **Conferir tudo antes de dormir**.
3. O Limiar abre no relógio. Permita os sensores. Seu batimento aparece no celular em até um minuto.
4. Ajuste o volume até quase não ouvir.
5. Toque em **Permitir que rode a noite toda**, se o botão aparecer.

À noite, deixe o relógio com mais de 60% de bateria e bem ajustado no pulso, e o celular na tomada. Toque em **Começar a noite**. O relógio começa junto. Para parar nele, toque duas vezes em **Parar**. O uso completo está em [Limiar](../android/README.md).

## 12. No fim

Desligue a **Depuração sem fio** no relógio e a **Depuração USB** no celular. Ligue de novo o **Bloqueador automático**.

## Comandos prontos para o relógio

Para quem já pareou o relógio uma vez. Ligue a **Depuração sem fio** e deixe essa tela aberta. No [lucido-installer.zip](https://github.com/murilonerdx/rumo-limiar/raw/main/downloads/lucido-installer.zip) extraído, abra **`relogio.bat`**. Ele acha o relógio na rede e mostra um menu: atualizar tudo, trocar o mostrador, ver a tela no computador e gravar em vídeo.

### À mão, no Prompt de Comando

Instale o scrcpy, que já traz o `adb`. Depois feche o Prompt de Comando e abra de novo, dentro da pasta extraída:

```
winget install --exact --id Genymobile.scrcpy
```

Troque o endereço pelo que aparece na tela **Depuração sem fio**. A porta muda. Cole uma linha por vez:

```
set RELOGIO=192.168.0.10:40000
adb connect %RELOGIO%
```

Atualizar o app e os mostradores. Cada linha deve responder `Success`:

```
adb -s %RELOGIO% install -r apps\rumo-watch.apk
adb -s %RELOGIO% install -r apps\rumo-mapa.apk
adb -s %RELOGIO% install -r apps\rumo-ponteiros.apk
adb -s %RELOGIO% install -r apps\rumo-face.apk
```

Trocar o mostrador. Use `app.rumo.mapa` (mapa astral), `app.rumo.ponteiros` ou `app.rumo.mostrador` (digital):

```
set ACAO=com.google.android.wearable.app.DEBUG_SURFACE
set TROCA=--es operation set-watchface --es watchFaceId app.rumo.mapa
adb -s %RELOGIO% shell am broadcast -a %ACAO% %TROCA%
```

Ver a tela do relógio no computador, e gravar em vídeo:

```
scrcpy -s %RELOGIO% --no-audio
scrcpy -s %RELOGIO% --no-audio --record "%USERPROFILE%\Videos\relogio.mp4"
```

Se um círculo mostrar outro dado, segure a tela da hora, toque em **Personalizar** e escolha **Hora planetária** na esquerda e **Mansão lunar** embaixo.

## Se der errado

| O que aparece | O que fazer |
|---|---|
| O computador não vê o celular | Aceite o aviso no celular, desligue o Bloqueador automático e troque o cabo. Alguns só carregam |
| Não pareou | O código muda toda vez. Abra **Parear novo dispositivo** de novo |
| Não conecta ao relógio | Use a porta da tela **Depuração sem fio**, não a do pareamento. Confira o Wi-Fi |
| O mostrador não foi instalado | O relógio tem um Wear OS mais antigo que o 4. O app funciona mesmo assim |
| `INSTALL_FAILED_UPDATE_INCOMPATIBLE` | Há uma versão com outra assinatura. No Limiar, ligue antes a **Cópia na nuvem** e anote o código: desinstalar apaga suas noites. Depois instale de novo |
| O Limiar para durante a noite | Tire o app da economia de bateria e toque em **Permitir que rode a noite toda** |

## Sem computador

No celular, baixe [rumo-phone.apk](https://github.com/murilonerdx/rumo-limiar/raw/main/downloads/rumo-phone.apk) ou [limiar-phone.apk](https://github.com/murilonerdx/rumo-limiar/raw/main/downloads/limiar-phone.apk), abra o arquivo e permita a instalação. O relógio ainda precisa do computador.

## Atualizar e desinstalar

Para atualizar, rode o instalador novo por cima. Seus dados ficam. Para remover, desinstale como qualquer app. Isso apaga os dados guardados nele.
