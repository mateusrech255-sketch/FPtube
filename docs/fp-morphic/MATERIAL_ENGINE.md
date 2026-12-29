# Morphic Material Engine

Implementação:
- [MorphicMaterialEngine.kt](../../core/ui/src/main/java/br/com/fpagency/fptube/morphic/materials/MorphicMaterialEngine.kt)
- [MorphicShaders.kt](../../core/ui/src/main/java/br/com/fpagency/fptube/morphic/rendering/MorphicShaders.kt)

## Oito Materiais Digitais (`MorphicMaterialType`)

| Material | Característica | Uso típico |
|---|---|---|
| `CORE` | Superfície estrutural equilibrada e chanfro fino | Cards padrão e contêineres |
| `SATIN` | Brilho direcional acetinado e sombra sutil | Painéis interativos, Settings e MiniPlayer |
| `CARBON` | Acabamento mineral escuro de baixo reflexo | Resumos de telemetria, Privacidade, SegmentedSelector |
| `CERAMIC` | Acabamento limpo e reflexivo | Destaques leves em modo claro |
| `TITANIUM` | Borda especular acentuada e densidade visual | `MorphicBar` e `MorphicNavigationRail` |
| `AURORA` | Tingimento contextual sutil pela cor ativa | Cards selecionados e opções de formato ativas |
| `MATTE` | Sem gradiente nem microtextura | Fallback/baixo contraste decorativo |
| `ADAPTIVE` | Resolve dinamicamente (`AURORA` se selecionado, `SATIN` se ativo, `CORE` caso contrário) | Componentes orientados a estado |

## Pipeline Renderizador por Nível (`MorphicQualityTier`)

1. **`ESSENTIAL` (ou API 30–32 sem sheen)**: preenchimento sólido mineral + borda simples (0 shaders, 0 sombras).
2. **`BALANCED`**: gradiente linear oblíquo (135°) + borda chanfrada de dois tons cacheados em `drawWithCache`.
3. **`ADVANCED` / `ULTRA` (API 33+)**: `RuntimeShader` AGSL estático compilado e validado via `isAgslSupported()`.

## Correção Crítica AGSL (`layout(color)`)

Durante a revisão do SDK 37 (`android.graphics.RuntimeShader`), verificou-se que `setColorUniform(...)` exige o qualificador `layout(color)` nos uniforms AGSL:

```glsl
uniform float2 uSize;
layout(color) uniform half4 uBaseColor;
layout(color) uniform half4 uEndColor;
uniform float4 uRimColor;
uniform float uGrain;
uniform float uSheen;
```

Além disso, `uRimColor` é enviado via `setFloatUniform("uRimColor", r, g, b, a)` com cast explícito para `half3` no cálculo do sheen, e `isAgslSupported()` executa uma validação real de binding de uniforms antes de cachear o resultado. **Nenhum uniform de tempo é animado em superfícies estáticas.**
