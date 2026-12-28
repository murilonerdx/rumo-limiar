# Como instalar

[English](INSTALL.md)

Este manual instala o **Rumo** (céu, tarô, rituais e dia a dia) e o **Limiar** (sonho lúcido) no celular e no relógio. Leva uns 15 minutos. As imagens de configuração são ilustrações: os nomes dos menus podem mudar um pouco de um aparelho para outro.

## O que você precisa

- Computador com **Windows** e internet
- Celular com **Android 9** ou mais novo e um cabo USB que passe dados
- Relógio com **Wear OS 3** ou mais novo, como o Galaxy Watch4 em diante e o Pixel Watch
- Relógio e computador no **mesmo Wi-Fi**

Os mostradores pedem Wear OS 4 ou mais novo. iPhone, Apple Watch, Galaxy Watch com Tizen, Amazfit, Huawei e Garmin não funcionam.

> **Antes de usar o Limiar:** som e luz durante o sono podem deixar o sono mais agitado. Não use sem orientação profissional se você tem epilepsia, psicose, mania ou dissociação. Não dirija logo depois de uma sessão ou de uma noite ruim. O app não é um aparelho médico e não garante sonhos lúcidos.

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

1. Baixe o `lucido-installer.zip` em [Releases](https://github.com/murilonerdx/lucido/releases/latest).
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

Segure o dedo na tela da hora, deslize até **Rumo Ponteiros** e toque. Para mudar cor, fundo, ponteiros, números e círculos, segure de novo e toque em **Personalizar**. O mostrador digital se chama **Rumo**.

## 8. Primeiro uso

**Idioma:** os apps usam o idioma do celular e do relógio. Em português, aparecem em português. Em qualquer outro idioma, em inglês. Para trocar, mude o idioma do aparelho.

**Rumo:**

1. Abra no celular e permita a localização. Escolha a cor e o horário de trabalho e toque em **Começar**.
2. Abra no relógio e permita a localização. O relógio também recebe a do celular por Bluetooth e usa a mais nova para planetas, Lua e horas.
3. Sem localização? Escolha uma cidade em **Ajustes > Local**, no celular ou no relógio.
4. No relógio, toque no centro da tela inicial para abrir o menu e deslize ou gire a borda para trocar de página. O tarô fica em **Práticas > Oráculo**. No celular, em **Ritual com cartas**.
5. Para o seu mapa, informe data, hora e cidade em **Nascimento** no celular ou **Meu nascimento** nos ajustes do relógio.
6. Ligue o **SOS** só se quiser, e dê o código só a quem você confia. Ele envia sua localização e não chama a polícia.

**Limiar:** teste de dia.

1. Conecte o fone, se for usar.
2. No celular, toque em **Conferir tudo antes de dormir**.
3. O Limiar abre no relógio. Permita os sensores. Seu batimento aparece no celular em até um minuto.
4. Ajuste o volume até quase não ouvir.
5. Toque em **Permitir que rode a noite toda**, se o botão aparecer.

À noite, deixe o relógio com mais de 60% de bateria e o celular na tomada, e toque em **Começar a noite**.

## 9. No fim

Desligue a **Depuração sem fio** no relógio e a **Depuração USB** no celular. Ligue de novo o **Bloqueador automático**.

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

No celular, baixe `rumo-phone.apk` ou `limiar-phone.apk` em [Releases](https://github.com/murilonerdx/lucido/releases/latest), abra o arquivo e permita a instalação. O relógio ainda precisa do computador.

## Atualizar e desinstalar

Para atualizar, rode o instalador novo por cima. Seus dados ficam. Para remover, desinstale como qualquer app. Isso apaga os dados guardados nele.
