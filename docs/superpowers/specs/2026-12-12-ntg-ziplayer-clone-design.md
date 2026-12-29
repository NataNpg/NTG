# NTG — clone do Ziplayer 0.9.5 com lista local e QR celular→TV

Data: 2026-12-12
Alvo: `E:\Downloads- NT\ziplayer-0.9.5.apk` (app.ziplayer.android, versionCode 34, versionName 0.9.5)
Evidência da engenharia reversa: `recon/jadx/` (jadx 1.5.6), `recon/brand/`

## Contexto e limite do clone

O APK está ofuscado com R8 full-mode: 5.226 classes em `defpackage` (~617 mil linhas),
corrotinas rebaixadas a máquinas de estado. Não existe fonte recuperável para um clone 1:1.

O Ziplayer é um app de **conta na nuvem**: login em `https://ziplayer.app/api/auth/login`
com campos "Espaço de acesso" + "Usuário" + "Senha" (`defpackage/f62.java`). Catálogo, EPG,
futebol, VOD, downloads e push vêm da API deles. Não há M3U local nem Xtream no app original.
O único QR existente é o do suporte no Telegram (`/api/app/support-qr.png`).

Portanto "retirar o login" significa trocar o modelo de conta-na-nuvem por **lista local**.
O NTG reproduz a identidade visual e a UX de player do Ziplayer, não o backend dele.

Decisões aprovadas pelo usuário:
1. Fidelidade = visual + player, lista local (não patch em smali, não UI própria minimalista).
2. QR = a TV mostra o QR, o celular escaneia e envia a lista (TVs não têm câmera).
3. Seções = canais ao vivo, filmes e séries, guia EPG (XMLTV), favoritos + continuar assistindo,
   e perfis locais múltiplos ("Quem está assistindo?").
4. Abordagem = projeto Gradle novo neste workspace, portando as peças provadas de
   `E:\NTPlayNomade` (parser M3U, cliente Xtream, parser EPG, servidor HTTP + página web, QR).

## Identidade visual extraída do alvo

Paleta (`defpackage/k54.java`, longs decodificados):
- primary `#0066FF`, acento ciano `#00D1FF`, realces `#31A8FF` / `#2099F5` / `#367CDB` / `#1B429C`
- background `#0B1426`; superfícies `#111F36`, `#111D30`, `#121F32`, `#111B2C`; surfaceVariant `#1E2A44`
- outline `#26354C`; onBackground `#EAF2FF`; texto secundário `#A8B2C0` / `#8DA2C4`
- erro `#D7263D` / `#FF6B6B`

Tipografia: **Anton** (títulos/display) + **Inter** regular/medium/semibold/bold (corpo).
Os TTFs estão em `recon/jadx/resources/res/font/` e são copiados para o projeto.
Logo: "Z" em gradiente azul→ciano + wordmark; o NTG usa wordmark próprio "NTG" no mesmo estilo
(`recon/brand/brand_logo.png` é a referência de estilo, não o asset a copiar).

## Arquitetura

Projeto Gradle de um módulo `:app`, pacote `app.ntg.android`, label `NTG`, versionName `1.0` (1).
Kotlin 2.2.10, AGP 8.13.2, Gradle 8.13 (wrapper em cache), JDK 17, compileSdk 36, targetSdk 36,
minSdk 24. Compose BOM + Material3. Dependências: media3-exoplayer/hls/dash/ui, zxing core
(só encode), coil-compose, gson. Sem Firebase, sem push, sem serviço de downloads.

Pacotes e fronteiras:
- `data` — modelos (Profile, Source, Channel, VodItem, Series, Episode, EpgEvent, Progress),
  `Store` (SharedPreferences para fontes/perfil ativo + JSON em filesDir por perfil),
  `ProfileManager`. Nada de UI aqui.
- `source` — `M3UParser`, `XtreamClient`, `EpgParser`, `PlaylistLoader` (detecta o tipo da fonte),
  `CatalogRepository` (unifica canais/VOD/séries por fonte, cache snapshot em JSON).
  Não conhece Compose nem Android UI; testável em JVM.
- `transfer` — `ConfigServer` (HTTP ServerSocket, portas 8080–8090, fallback aleatória),
  `WebPages` (página mobile PT-BR), `QrEncoder` (zxing), `NetworkUtil` (IP local).
  Recebe uma callback `(Source) -> Unit`; não conhece o resto do app.
- `ui` — `Theme` (paleta + Anton/Inter), `MainActivity` e telas Setup/Perfis/Home/Canais/Filmes/
  Séries/Guia/Config, `PlayerActivity`. Consome `CatalogRepository` e `transfer`.
- `player` — wrapper fino do Media3 (prepare/play/pause/seek/zapping/progresso).
  As telas não tocam no ExoPlayer diretamente.

## Fluxo de dados

1. Primeiro abrir → SetupScreen: QR `http://IP_DA_TV:PORTA` + fontes salvas + entrada manual.
   O `ConfigServer` só roda enquanto essa tela está visível; para ao sair.
2. Celular escaneia → página com três abas (URL M3U / upload `.m3u` / Xtream host+user+pass)
   e campo opcional de URL XMLTV → POST `/config` → a TV valida, salva a fonte, baixa o
   catálogo com progresso na tela e navega para Perfis/Home.
3. Perfis locais: criar/renomear/apagar; favoritos e progresso por perfil. Sem PIN nesta versão.
4. Home com rail lateral: Canais, Filmes, Séries, Guia, Favoritos, Configurações.
   Canais: categorias de `group-title` (M3U) ou categorias Xtream, busca por nome/número, logos.
   Player fullscreen: OK pausa, ◀ ▶ ±10 s, ↑↓ zapping, Voltar fecha (mesmo contrato do Ziplayer).
5. Filmes/Séries: Xtream `get_vod_streams`, `get_series`, `get_series_info` (capas, sinopse,
   temporadas/episódios). Em M3U pura, um grupo cujo `group-title` casa (sem diferenciar
   maiúsculas) com `filme|movie|vod|cinema` vira a seção Filmes; os demais grupos viram
   canais ao vivo. Séries ficam de fora em M3U pura por falta de estrutura de temporada —
   limitação registrada, não bug calado.
6. Guia: XMLTV → agora/próximos por canal. Sem URL XMLTV, a tela explica o que falta.
7. Favoritos e "continuar assistindo" gravados por perfil em JSON.

## Erros, limites e offline

- Snapshot do catálogo em JSON por fonte para abrir sem internet; falha de rede mostra o
  cache com aviso de desatualizado.
- Falha de fonte: mensagem PT-BR clara + "tentar de novo"; sem retry infinito.
- Xtream com credencial inválida: mensagem explícita de usuário/senha, não erro genérico.
- `networkSecurityConfig` libera cleartext (listas IPTV são quase sempre http), como no alvo.
- Upload `.m3u` limitado a 20 MB; parse em streaming; `largeHeap=true` como no original.
- Servidor de transferência fecha ao sair da SetupScreen; nenhuma porta fica aberta em Home.

## Verificação

- Testes JVM: `M3UParser` (EXTINF com tvg-id/tvg-logo/group-title e variantes), `XtreamClient`
  (JSON fixture), `EpgParser`, detecção de tipo de fonte, `Store` por perfil.
- Build release assinado com keystore novo (keytool) e verificado com `apksigner verify`.
- Instalação via adb se houver aparelho ou emulador disponível; caso contrário, declarar
  explicitamente que a UI não foi testada em dispositivo.
- Relatório de paridade em `06-delivery/`: reproduzido / de fora / por quê.

## Entrega

- `06-delivery/NTG-1.0.apk` + keystore de assinatura + relatório de paridade.
- Fora do escopo (dependiam da nuvem do Ziplayer): futebol ao vivo, downloads offline,
  push/Firebase, perfis na nuvem, termos de uso, diagnóstico de conexão do provedor,
  atualização in-app via `/api/app/android/latest`.