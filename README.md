# Lil TV + Lil Controller

Dois apps feitos para o projetor **HY320** (Android 11, Allwinner H713):

## 📺 Lil TV

Launcher personalizado estilo Apple TV com Liquid Glass: fundo cinematográfico
rotativo (Showcase), fileiras de Favoritos e Apps com navegação por D-pad,
dock de vidro (Wi-Fi, Bluetooth, Ajustes, Apps e **Lil Controller**) e faixa
de indicadores de hardware (temperatura, CPU, RAM, espaço e internet).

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

Na tela inicial da Lil TV, abra o item **Lil Controller** no dock e aponte a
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
