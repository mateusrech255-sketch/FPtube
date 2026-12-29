# Morphic Adaptive Performance Engine

Implementação: [MorphicPerformanceEngine.kt](../../core/ui/src/main/java/br/com/fpagency/fptube/morphic/performance/MorphicPerformanceEngine.kt).

## Cinco Modos (`MorphicQualityMode`)

1. **`AUTO`** (padrão): seleciona dinamicamente entre `ESSENTIAL`, `BALANCED`, `ADVANCED` e `ULTRA`.
2. **`ESSENTIAL`**: superfícies sólidas, zero shaders, zero sombras, animações simplificadas.
3. **`BALANCED`**: gradientes direcionais cacheados e chanfro duplo sem AGSL.
4. **`ADVANCED`**: AGSL estático (API 33+) + sombras suaves controladas (fallback `BALANCED` em API 30–32).
5. **`ULTRA`**: máxima fidelidade estática compatível com API 33+ sem loops contínuos.

## Máquina de Decisão e Histerese Assimétrica

```mermaid
stateDiagram-v2
    [*] --> ULTRA: API 33+ ocioso
    [*] --> BALANCED: API 30-32 ocioso
    ULTRA --> ADVANCED: 2..4 downloads ativos ou tela cheia
    ULTRA --> BALANCED: 5+ downloads ou térmico MODERATE
    ADVANCED --> BALANCED: 5+ downloads ou térmico MODERATE
    BALANCED --> ESSENTIAL: Power Save / Low RAM / Térmico SEVERE+
    ADVANCED --> ESSENTIAL: Power Save / Low RAM / Térmico SEVERE+
    ULTRA --> ESSENTIAL: Power Save / Low RAM / Térmico SEVERE+
    ESSENTIAL --> BALANCED: Condição resolvida + janela 15s
    BALANCED --> ADVANCED: Condição resolvida + janela 15s
    ADVANCED --> ULTRA: Condição resolvida + janela 15s
```

- **Downgrade imediato**: protege downloads, reprodução, temperatura e bateria sem atraso.
- **Upgrade estabilizado (`upgradeHysteresisMs = 15_000L`)**: evita oscilações visuais contínuas quando a carga flutua.
- Testado unitariamente em [MorphicEnginesTest.kt](../../app/src/test/java/com/example/fptube/MorphicEnginesTest.kt).
