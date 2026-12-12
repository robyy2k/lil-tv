# Lil TV + Lil Controller

Dois apps feitos para o projetor **HY320** (Android 11, Allwinner H713):

## 📺 Lil TV

Launcher personalizado com fundo cinematográfico rotativo (Showcase),
home limpa só com os **Favoritos**, **menu lateral escondido** (D-pad ◀ a
partir do primeiro item da tela) com Início, Buscar, **Recentes**, Apps,
Timer e tela, **Lil Controller**, Skins e Ajustes, e faixa de indicadores
de hardware (temperatura, CPU, RAM, espaço e internet).

### Skins

Duas interfaces completas, trocáveis em **Skins** no menu lateral (a
escolha fica salva e vale para todas as telas):

- **Liquid Glass** — o visual original estilo Apple TV: vidro fumê,
  cantos bem arredondados, anel branco fino no foco.
- **Letreiro Neon** — cinema de rua retrô: fundo quase preto azulado,
  letreiro com lampadinhas âmbar ("★ EM CARTAZ ★" sobre o filme em
  destaque), neon magenta/ciano, tipografia condensada em caixa alta +
  monoespacada, scanlines sutis sobre o Showcase e cards pretos com
  borda dupla de neon na cor da marca do app; o foco acende o neon.

### Ícones próprios

Os ícones originais dos apps não combinam entre si, então a Lil TV
redesenha cada um como um tile uniforme na linguagem da skin ativa:
apps conhecidos (YouTube/SmartTube, Crunchyroll, Nuvio/Stremio,
Spotify, Netflix, YouCine, Play Store, Tailscale, PSP, MS Projetor…)
ganham um **glifo próprio desenhado em vetor** na cor da marca; os
demais usam o ícone original centralizado, com respiro consistente,
sobre um tile em gradiente da cor dominante do próprio ícone. No
Liquid Glass o tile é arredondado em gradiente da marca com glifo
branco; no Letreiro Neon é preto com borda de neon, scanlines e glifo
neon com brilho.

- Pacote: `com.lilgoat.tvlauncher`
- Fonte em [`lil-tv/`](lil-tv/) — Java puro, UI programática, build manual
  (aapt2 + javac + d8 + apksigner) com `lil-tv/build-linux.sh`.

## 🎮 Lil Controller

Controle remoto do projetor pelo celular: D-pad, mídia, teclado e atalhos,
conectando via ADB na rede local/Tailscale. É o antigo "Controle HY320",
renomeado e com logo própria.

- Pacote: `com.lilgoat.hy320remote`
- Fonte em [`lil-controller/`](lil-controller/).

### Instalar o Lil Controller no celular

Na tela inicial da Lil TV, abra o menu lateral (◀) e o item
**Lil Controller**, e aponte a
câmera do celular para o QR code — ou baixe direto:
**[LilController.apk](https://github.com/robyy2k/lil-tv/releases/latest/download/LilController.apk)**

1. Baixe o APK pelo QR/link.
2. Abra o arquivo e permita a instalação (se o Android perguntar, toque em
   "Instalar mesmo assim" — o app é distribuído fora da Play Store).
3. Abra o Lil Controller com o celular na mesma rede Wi-Fi do projetor;
   ele conecta sozinho.

## Downloads

Na [release mais recente](https://github.com/robyy2k/lil-tv/releases/latest):
`LilTV.apk` (launcher do projetor) e `LilController.apk` (controle no celular).

## Novidades da Lil TV v1.2.0

- **Home limpa**: só os Favoritos (+ Showcase, clima, relógio e hardware). O dock e as fileiras de Apps/Recentes saíram da home.
- **Menu lateral escondido**: abre com D-pad ◀ a partir do primeiro item da tela (ou tecla MENU), fecha com ▶/VOLTAR. Itens: Início, Buscar, Recentes, Apps, Timer e tela, Lil Controller, Skins e Ajustes (Wi-Fi/Bluetooth dentro de Ajustes).
- **Recentes** e **Apps** viraram telas de grade (6 colunas) pelo menu lateral; o menu de segurar OK funciona nas duas.
- **Skins**: Liquid Glass e a nova **Letreiro Neon** (ver acima), com troca salva e aplicada na hora.
- **Ícones próprios** por app e por skin (ver acima).

## Novidades da Lil TV v1.1.0

- **Recentes**: apps usados por último (estatísticas de uso do Android + histórico de aberturas pela Lil TV); clicar reabre o app.
- **Busca universal**: item Buscar no menu, teclado na tela navegável por D-pad (aceita também o teclado do Lil Controller), filtra os apps instalados e oferece buscar o termo no YouTube (SmartTube/YouTube TV) e na Play Store. A busca dentro de cada app depende do app.
- **Timer para desligar**: 30/60/90 min no menu Timer e tela, contagem ao lado do relógio, aviso 1 min antes e tentativa de dormir/desligar o projetor ao zerar.
- **Atalhos segurando OK** num app: abrir, favoritar/desfavoritar, limpar cache, informações do app e desinstalar.
- **Clima de São Luís** ao lado do relógio (Open-Meteo, sem chave, com cache).
- **Aviso de temperatura** se o projetor passar de 85 °C.
- **Modo noturno** (camada escura) e **Showcase configurável** (10 s / 18 s / 30 s / parado), no menu Timer e tela.
