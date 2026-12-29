# Biblioteca de Mídias — FPtube

Arquivos:
- [DownloadsViewModel.kt](../../app/src/main/java/com/example/fptube/ui/downloads/DownloadsViewModel.kt)
- [DownloadsScreen.kt](../../app/src/main/java/com/example/fptube/ui/downloads/DownloadsScreen.kt)
- [MorphicDownloadComponents.kt](../../app/src/main/java/br/com/fpagency/fptube/ui/morphic/downloads/MorphicDownloadComponents.kt)

## Recursos e Arquitetura

- **Pesquisa**: por título, canal/autor e plataforma (com estado salvo via `rememberSaveable`).
- **Filtros combináveis**: status (`Todos`, `Ativos`, `Concluídos`, `Pausados`, `Erros/Cancelados`), tipo de mídia (`Vídeo`, `Áudio`) e plataforma dinâmica extraída do banco.
- **Ordenação (`DownloadSortOrder`)**: 7 modos testados em `DownloadsSortAndSecurityTest` — `DATE_DESC`, `DATE_ASC`, `NAME_ASC`, `SIZE_DESC`, `DURATION_DESC`, `PLATFORM_ASC`, `MEDIA_TYPE`.
- **Visualização adaptativa**: alternância manual Lista (`LazyColumn`) / Grade (`LazyVerticalGrid(GridCells.Adaptive(310.dp))`), ativada automaticamente em janelas `MEDIUM`/`EXPANDED` com >= 4 itens.
- **Performance em listas**:
  - `key = { it.id }` (primitivo `Long`) e `contentType` diferenciando concluídos vs ativos.
  - Seleção múltipla via `isSelectedProvider: () -> Boolean` isolando recomposição no item.
  - `MorphicProgress(progressProvider = ...)` em fase de Draw.
  - Zero I/O de disco na Main Thread (`FormatUtils.formatSizeProgress` é 100% em memória; espaço livre via `StatFs` em `Dispatchers.IO`).
- **Ações por item**: Reproduzir, Ouvir no MiniPlayer, Detalhes técnicos (`MorphicMediaDetailsContent`), Compartilhar, Renomear, Excluir (com confirmação), Pausar, Retomar, Cancelar e Ver detalhes de erro.
- **Ações em lote**: Selecionar tudo, Desmarcar, Pausar selecionados, Retomar selecionados e Excluir selecionados (com diálogo de confirmação).
