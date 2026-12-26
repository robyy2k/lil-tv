# Lil TV + Lil Controller

Dois apps feitos para o projetor **HY320** (Android 11, Allwinner H713):

## 📺 Lil TV

Launcher personalizado com fundo cinematográfico rotativo (Showcase),
home com **Recentes** e **Favoritos** (na skin Cinema, só os três
streamings em carrossel), **menu lateral escondido** (D-pad ◀ a partir
do primeiro item da tela; na Cinema, ▲/▼ ou tecla MENU) com Início,
Buscar, **Recentes**, Apps, Timer e tela, **Lil Controller**, Skins,
Perfil, Entradas/HDMI e Ajustes, e faixa de indicadores de hardware (temperatura, CPU, RAM,
espaço e internet).

### Skins

Cinco interfaces completas, trocáveis em **Skins** no menu lateral (a
escolha fica salva por perfil e vale para todas as telas):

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
- **Arcade** — retrô anos 80/90: céu estrelado, sol listrado e grade
  neon em perspectiva, apps como cartuchos, tipografia mono em caixa
  alta, "INSERT COIN". Home com Recentes + Favoritos.
- **Lo-fi** — tons quentes de fim de tarde, chuva fina, relógio grande
  à esquerda com data/clima/perfil e as fileiras à direita. Home com
  Recentes + Favoritos.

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

Controle remoto do projetor pelo celular: D-pad, modo mouse (touchpad), mídia, teclado e atalhos,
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

## Novidades da Lil TV v2.0.0

- **Sons de navegação** sintetizados estilo console (clique/confirmar), com liga/desliga em **Ajustes** (padrão: ligados).
- **Animação de abertura** na partida fria (logo + cascata, ~1 s, pulável com qualquer tecla) e **transição ao abrir app** (o card expande e a tela escurece; fade-in ao voltar).
- **Protetor de tela Cinema**: após 2/5/10 min sem uso na home (padrão 5, configurável em Ajustes/Timer e tela), relógio vermelho discreto com grão de filme e deslocamento lento anti burn-in; qualquer tecla acorda consumindo a tecla.
- **Agora tocando**: card discreto na home quando há mídia tocando (MediaSession), com título/artista/app e botões focáveis de pausar/retomar e próxima faixa. Precisa conceder o listener uma vez via ADB: `cmd notification allow_listener com.lilgoat.tvlauncher/com.lilgoat.tvlauncher.MediaNotificationListener`. Apps que não expõem título mostram o nome do app.
- **Entradas/HDMI** no menu lateral: tenta a tela de entradas do sistema; no HY320 não há essa tela, então abre os Ajustes do sistema com aviso (sem item morto).
- **Perfis Roberth/Jucy**: favoritos, skin e modo noturno próprios por perfil; troca em **Perfil** no menu lateral, nome do perfil aparece na home.
- **Backup de configurações** em Ajustes: exportar/importar `/sdcard/LilTV/backup.json` (favoritos dos dois perfis, skins, modo noturno, timer, sons, protetor e Showcase); se o scoped storage bloquear, usa a pasta do app em `/sdcard/Android/data/com.lilgoat.tvlauncher/files/`.
- **Skins Arcade e Lo-fi** (ver acima) — cinco skins no total.
- Correções: menus centrais **roláveis** com foco que acompanha (Exportar/Importar backup alcançáveis em todas as skins), rótulos de menu/cards sem truncar nas skins estilizadas.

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

## 🪶 Lil TV Lite

Versão minimalista para **TV Box fraco** (testada num Intelbras Izy Play
com 1 GB de RAM e Android 10): uma tela só, sem recomendações, sem
propaganda e sem serviços em segundo plano. APK de **25 KB**.


- **4 apps grandes**: os primeiros instalados no aparelho entre
  Globoplay, YouTube, YouCine, Claro TV, Netflix, Prime Video, Disney+,
  Max, Spotify e Plex — card de app que você não tem não aparece.
- Relógio e data em português, fileira **TV ao vivo / Apps / Ajustes /
  Lil Controller** (o botão TV ao vivo só aparece com o app abaixo
  instalado).
- Mostra o **IP local do aparelho** no rodapé e na tela do Lil
  Controller (com QR para baixar o controle no celular).
- Mesmo pacote do Lil TV completo (`com.lilgoat.tvlauncher`): instale
  **um ou outro**. Fonte em [`lil-tv-lite/`](lil-tv-lite/), build com
  `lil-tv-lite/build.sh`.

Para usar como tela inicial: instale o APK, aperte HOME e escolha o
**Lil TV Lite** como padrão (ou via ADB:
`cmd package set-home-activity --user 0 com.lilgoat.tvlauncher/.MainActivity`).

## 📡 TV ao vivo

Canais abertos brasileiros ao vivo num app leve (ExoPlayer): **Globo,
GloboNews, SBT, Record, Band** no topo e mais de 380 canais da lista
pública [iptv-org](https://github.com/iptv-org/iptv). Troca de canal
pelo D-pad, Canal +/− e teclas de mídia do Lil Controller
(play/pause, próximo/anterior). Alguns canais podem estar fora do ar
na fonte. Pacote `com.lilgoat.tvaovivo`, fonte em
[`tv-ao-vivo/`](tv-ao-vivo/), build com `tv-ao-vivo/build.sh`
(baixa as dependências do Media3 na primeira vez).

## 🎮 Lil Controller v2.7.0

Controle pelo celular via ADB na **rede local**, com **descoberta
automática**: ao abrir, ele procura os aparelhos na mesma Wi-Fi e
**conecta sozinho** — se achar vários, conecta no último usado e lista
os outros na aba Mais pra trocar com um toque; digitar o IP
manualmente continua possível. Sem nenhum IP embutido. Funciona no
projetor HY320 e em TV boxes comuns — onde o Android bloqueia o
método antigo de envio de teclas, sobe um injetor próprio. Abas
Controle, Mídia, **Apps** (todos os apps do aparelho conectado, com
nome e ícone reais, abrindo com um toque e busca pra filtrar),
**Enviar**, Teclado e Mais, com feedback háptico.

**Enviar arquivos em alta velocidade** (novo na v2.7.0): escolha um ou
vários arquivos — ou compartilhe de qualquer app pra Lil Controller —
e eles vão direto do celular pro aparelho pela rede local, sem passar
pelo ADB (que é o gargalo), com progresso, velocidade e tempo
restante. Cai em `Download/LilController`, com integridade conferida;
se for APK, instala sozinho ao terminar (opcional).

<!-- release v2.3.0 -->
