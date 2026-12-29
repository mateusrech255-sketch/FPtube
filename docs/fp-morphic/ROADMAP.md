# Roadmap — FP Morphic × FPtube

## Curto Prazo
- Adicionar `debugImplementation("androidx.compose.ui:ui-tooling")` (se aprovado para o build debug) para habilitar `ComposeViewAdapter` nos Previews e Visual Lint.
- Executar sessão de `gfxinfo` / `JankStats` / `Perfetto` com o dispositivo físico `SM_A346M` desbloqueado, cobrindo rolagem de biblioteca extensa (100+ itens), transições de aba, busca e reprodução de vídeo 1080p/4K.
- Gerar **Baseline Profiles** e módulo **Macrobenchmark** para reduzir Cold Start e jank de primeira renderização em release.
- Completar tradução nativa das novas chaves de `strings.xml` nos 27 idiomas secundários (atualmente PT/EN/ES completos).

## Médio Prazo
- Extrair `br.com.fpagency.fptube.morphic` para módulo/pacote independente compartilhável diretamente entre **FPtube** e **FPedit**.
- Avaliar `SharedTransitionLayout` entre `MorphicDownloadCard`, `MorphicMiniPlayer` e `MorphicPlayerOverlay` com verificação de visibilidade (`Modifier.onVisibilityChanged`).
- Avaliar suporte a legendas externas selecionáveis pelo usuário (`.srt`/`.vtt` via SAF) e fila de reprodução contínua na biblioteca.
- Investigar redução do footprint de PSS de `MorphicShaders` (compartilhamento de instância `RuntimeShader` por material em vez de uma instância por nó em listas).
