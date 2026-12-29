# Filosofia de Design — FP Morphic

**Slogan:** Beyond Glass. Beyond Static.  
**Conceito:** Adaptive Digital Matter.

## Diferenciação Estética e Técnica

O FP Morphic não replica Liquid Glass, Glassmorphism, Neumorphism, Fluent Design ou Skeuomorphism. A superfície não tenta imitar vidro molhado com blur permanente; ela se comporta como **matéria digital calibrada** (titânio, cetim, carbono, cerâmica), com bordas de chanfro direcional (luz superior-esquerda, sombra inferior-direita) e adaptação de forma orientada a estado.

## Os Oito Pilares

1. **Adaptive Geometry**: cantos e silhuetas evoluem continuamente conforme seleção e atividade (`MorphicShapeTokens.adaptiveCorner`, deflexão da crista superior da `MorphicBar`).
2. **Digital Matter**: acabamentos físicos discretos (`CORE`, `SATIN`, `CARBON`, `CERAMIC`, `TITANIUM`, `AURORA`, `MATTE`, `ADAPTIVE`) com microtextura mineral estática em AGSL (API 33+) e fallback de gradiente limpo em API 30–32.
3. **Contextual Intelligence**: regras determinísticas (`MorphicContextState`) ajustam visual e complexidade conforme downloads ativos, reprodução, economia de bateria, temperatura e tamanho de janela — sem IA desnecessária.
4. **Physical Motion**: molas amortecidas (`dampingRatio` 0.78–0.86, `stiffness` 280–700) e durações calibradas (80–150 ms micro, 150–250 ms comuns, 250–400 ms estruturais), interrompíveis e reversíveis.
5. **Dynamic Illumination**: reflexo especular pontual na posição exata do toque (`MorphicTouchNode`) e iluminação contextual suave derivada da miniatura (`MorphicAmbientEngine`), sem alterar o conteúdo de vídeo.
6. **Spatial Hierarchy**: elevação e contraste tonal (`canvas` < `surfaceCarbon` < `surfaceCore` < `surfaceSatin` < `surfaceElevated` < `surfaceTitanium`) estabelecem hierarquia funcional sem sombras exageradas.
7. **Tactile Interaction**: compressão física sutil em `Modifier.Node` combinada com feedback háptico nativo opcional (`MorphicHaptics`, sem exigir permissão `VIBRATE`).
8. **Performance First**: zero loops contínuos em superfícies estáticas, leituras de progresso e animação deferidas para Layout/Draw, fallback imediato para `ESSENTIAL` sob pressão térmica/energética.

## Ordem Absoluta de Prioridades

1. Segurança e privacidade
2. Integridade de arquivos e dados
3. Estabilidade do aplicativo
4. Continuidade dos downloads
5. Reprodução audiovisual
6. Responsividade
7. Acessibilidade
8. Eficiência energética
9. Compatibilidade
10. Identidade visual
11. Sofisticação gráfica
12. Efeitos decorativos
