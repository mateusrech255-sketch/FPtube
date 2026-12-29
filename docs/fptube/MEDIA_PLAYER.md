# Player Audiovisual, Cinema e MiniPlayer — FPtube

Arquivos:
- [MorphicPlaybackManager.kt](../../app/src/main/java/br/com/fpagency/fptube/ui/morphic/player/MorphicPlaybackManager.kt)
- [MorphicPlayerOverlay.kt](../../app/src/main/java/br/com/fpagency/fptube/ui/morphic/player/MorphicPlayerOverlay.kt)
- [MorphicMiniPlayer.kt](../../app/src/main/java/br/com/fpagency/fptube/ui/morphic/player/MorphicMiniPlayer.kt)
- [MorphicAmbientEngine.kt](../../app/src/main/java/br/com/fpagency/fptube/ui/morphic/player/MorphicAmbientEngine.kt)
- [VideoPlayerActivity.kt](../../app/src/main/java/com/example/fptube/ui/player/VideoPlayerActivity.kt)

## Instância Única Compartilhada

`MorphicPlaybackManager` (`@Singleton`) gerencia **uma única instância sob demanda de `ExoPlayer` + `MediaSession`**, eliminando recriação ao alternar abas, temas, orientação ou entre `MorphicMiniPlayer` e `VideoPlayerActivity`.

- **Separação de estados**: `sessionState` (metadados, `isPlaying`, `isBuffering`, faixas, erro) separado de `timelineState` (`positionMs`, `durationMs`, `bufferedMs` a cada 250 ms apenas enquanto reproduzindo).
- **Decodificação**: prioridade a decoders de hardware via `MediaCodecSelector`, com fallback automático para software decoder em erros de codec ou `goldfish`.
- **Retomada de posição**: LRU persistido em `SettingsManager.PLAYBACK_POSITIONS_JSON` (máx. 50 entradas), ignorando trechos iniciais (<2 s) e finais (últimos 5 s).

## Morphic Cinema & Fidelidade Visual

Em reprodução de vídeo, `PlayerView` (`useController = false`) é renderizado sobre `#000000` **sem qualquer shader, blur, tint ou filtro sobre o quadro**, preservando fidelidade cromática, nitidez, proporção original (`RESIZE_MODE_FIT` / alternável para `ZOOM`) e HDR.

- Ocultação automática dos controles após 3500 ms em reprodução.
- Duplo-toque esquerdo/direito com intervalo configurável (`5s`, `10s`, `15s`).
- Velocidade (`0.5x`..`2.0x`), seleção de faixas de áudio/legendas reais de `Player.currentTracks`, rotação e Picture-in-Picture (`supportsPictureInPicture="true"`).

## Morphic Ambient Engine

Calcula a cor dominante apenas a partir da miniatura (Coil `size(24, 24)`, `allowHardware(false)`, cache LRU 32 entradas), **sem readback de GPU nem IA/NPU**. É desativado automaticamente em economia de bateria, `ESSENTIAL`, `reduceMotion` ou quando desabilitado pelo usuário.
