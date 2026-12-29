# Morphic Touch Engine & Haptics

Implementação:
- [MorphicTouchEngine.kt](../../core/ui/src/main/java/br/com/fpagency/fptube/morphic/interaction/MorphicTouchEngine.kt)
- [MorphicHaptics.kt](../../core/ui/src/main/java/br/com/fpagency/fptube/morphic/haptics/MorphicHaptics.kt)

## Arquitetura `Modifier.Node` (Zero `Modifier.composed`)

`Modifier.morphicTouch(...)` segue rigorosamente as diretrizes modernas do Jetpack Compose:
- `MorphicTouchElement` (imutável, `data class` com `equals`/`hashCode` automáticos).
- `MorphicTouchNode` implementando `PointerInputModifierNode`, `LayoutModifierNode` e `DrawModifierNode`.
- `Animatable(1f)` (compressão física) e `Animatable(0f)` (intensidade de brilho radial) vivem como membros persistentes do node.
- A leitura de `PointerEventPass.Initial` **não consome** gestos, preservando `clickable`, `combinedClickable` e rolagem em `LazyColumn`/`LazyVerticalGrid`.
- A escala é aplicada via `placeWithLayer` (Layout/RenderLayer) e a iluminação radial é desenhada em `ContentDrawScope.draw()` — **zero recomposições ao tocar**.

## `MorphicHaptics` (Zero permissão `VIBRATE`)

Usa `View.performHapticFeedback(...)` com constantes nativas do Android 11+ (`API 30+`):

| Kind | Constante Android | Uso |
|---|---|---|
| `TICK` | `CLOCK_TICK` | Navegação, chips, sliders, switches |
| `TAP` | `KEYBOARD_TAP` | Ações secundárias e abertura de itens |
| `CONFIRM` | `CONFIRM` | Ações primárias e confirmação de download |
| `LONG_PRESS` | `LONG_PRESS` | Entrada no modo de seleção múltipla |
| `REJECT` | `REJECT` | Bloqueios ou erros |

Controlável diretamente pelo usuário em **Configurações → Acessibilidade → Feedback háptico**.
