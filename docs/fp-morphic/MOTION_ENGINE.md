# Morphic Motion Engine

Implementação: [MorphicMotionEngine.kt](../../core/ui/src/main/java/br/com/fpagency/fptube/morphic/motion/MorphicMotionEngine.kt).

## Tokens Temporais e Intensidade

O usuário pode configurar `Padrão`, `Suave` ou `Reduzida` em **Configurações → Aparência**, além da chave dedicada **Reduzir movimento** em **Configurações → Acessibilidade** e do respeito automático à escala de animação do Android (`Settings.Global.ANIMATOR_DURATION_SCALE`).

| Categoria | `Padrão` | `Suave` | `Reduzida` / `reduceMotion` |
|---|---:|---:|---:|
| Microinteração (`microDurationMs`) | `110 ms` (80–150 ms) | `140 ms` | `60 ms` (linear) |
| Transição comum (`commonDurationMs`) | `200 ms` (150–250 ms) | `240 ms` | `80 ms` (linear) |
| Transformação estrutural (`structuralDurationMs`) | `310 ms` (250–400 ms) | `360 ms` | `100 ms` (linear) |

## Física de Molas

- `microSpring()`: `dampingRatio = 0.78f`, `stiffness = 700f` (em `GENTLE`: `NoBouncy`, `520f`).
- `physicalSpring()`: `dampingRatio = 0.80f`, `stiffness = 380f` (utilizado pela deflexão da crista especular na `MorphicBar`).
- `structuralSpring()`: `dampingRatio = 0.86f`, `stiffness = 280f`.

## Regras de Performance

- Nenhuma ação do usuário aguarda animação terminar.
- Animações de escala/elevação/translação e da crista da `MorphicBar` ocorrem exclusivamente em `graphicsLayer { ... }` e `drawWithCache` (Draw phase, sem recomposição).
- `MorphicSkeleton` e `MorphicProgress` indeterminado pausam animações contínuas quando `effectiveReduceMotion` ou `ESSENTIAL` estão ativos.
