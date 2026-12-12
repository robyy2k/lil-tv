# Lil TV + Lil Controller

Dois apps feitos para o projetor **HY320** (Android 11, Allwinner H713):

## 📺 Lil TV

Launcher personalizado com fundo cinematográfico rotativo (Showcase),
home com **Recentes** e **Favoritos** (na skin Cinema, só os três
streamings em carrossel), **menu lateral escondido** (D-pad ◀ a partir
do primeiro item da tela; na Cinema, ▲/▼ ou tecla MENU) com Início,
Buscar, **Recentes**, Apps, Timer e tela, **Lil Controller**, Skins e
Ajustes, e faixa de indicadores de hardware (temperatura, CPU, RAM,
espaço e internet).

### Skins

Três interfaces completas, trocáveis em **Skins** no menu lateral (a
escolha fica salva e vale para todas as telas):

- **Liquid Glass** — o visual original estilo Apple TV: vidro fumê,
  cantos bem arredondados, anel branco fino no foco.
- **Letreiro Neon** — cinema de rua retrô: fundo quase preto azulado,
  letreiro com lampadinhas âmbar ("★ EM CARTAZ ★" sobre o filme em
  destaque), neon magenta/ciano, tipografia condensada em caixa alta +
  monoespacada, scanlines sutis sobre o Showcase e cards pretos com
  borda dupla de neon na cor da marca do app; o foco acende o neon.
- **Cinema** — reformulação de layout (variante "Pôsteres"): editorial
  preto/vermelho escuro, **sem Showcase/filmes girando**, eyebrow
  "SESSÃO PRIVADA", título "Cinema." extra-light e somente **Nuvio,
  Crunchyroll e YouCine** como pôsteres verticais numerados num
  **carrossel centrado** — o selecionado sempre no meio, maior e com
  glow vermelho; ◀▶ desliza os pôsteres entre as posições com animação
  e **loop infinito** nos dois sentidos. O menu lateral abre com
  **▲/▼** ou tecla MENU (dica "▲ MENU" no rodapé); VOLTAR/▶ fecha.

### Ícones

O **ícone original** de cada app é mantido — só adaptado para combinar
com o sistema: recorte arredondado (squircle), tamanho e respiro
uniformes e uma moldura/fundo discreto na paleta da skin ativa (a cor
da marca só tinge o fundo/moldura). Nada de ícone redesenhado do zero:
a identidade de cada app continua reconhecível.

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

Na tela inicial da Lil TV, abra o menu lateral (◀; na skin Cinema, ▲) e o item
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

## Novidades da Lil TV v1.3.0

- **Skin Cinema** ("Pôsteres"): carrossel centrado só com Nuvio, Crunchyroll e YouCine, loop infinito ◀▶ com animação de deslize/crescimento, sem Showcase. Menu lateral com **▲/▼** ou tecla MENU.
- **Recentes na home** das skins Liquid Glass e Letreiro Neon (fileira acima dos Favoritos; ▲▼ alterna entre as fileiras).
- **Ícones originais adaptados** em todas as skins (recorte arredondado + moldura discreta), substituindo os glifos desenhados.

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
