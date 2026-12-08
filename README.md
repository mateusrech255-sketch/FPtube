# FPtube

<p align="center">
  <strong>Baixador de mídia para Android focado em privacidade, desempenho e conformidade com Scoped Storage.</strong>
</p>

<p align="center">
  <a href="https://github.com/mateusrech255-sketch/FPtube/releases/latest">
    <img src="https://img.shields.io/github/v/release/mateusrech255-sketch/FPtube?label=Download%20APK&color=2ea44f&style=for-the-badge" alt="Download última versão" />
  </a>
  <img src="https://img.shields.io/badge/Android-11%2B%20(API%2030%2B)-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Android 11+" />
  <img src="https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin & Jetpack Compose" />
  <a href="LICENSE">
    <img src="https://img.shields.io/badge/Licen%C3%A7a-MIT-blue?style=for-the-badge" alt="Licença MIT" />
  </a>
</p>

---

## Como baixar e instalar o App

### 1. Baixar pelo GitHub Releases (Recomendado)

1. Acesse a página oficial de lançamentos:
   **[Baixar a última versão do FPtube (GitHub Releases)](https://github.com/mateusrech255-sketch/FPtube/releases/latest)**
2. Na seção **Assets** da versão mais recente, baixe o arquivo `.apk`:
   - **`fptube-vX.Y.Z.apk`** (ex.: `fptube-v1.0.0.apk`) — Edição completa (FOSS) recomendada para instalação direta no Android (inclui todas as plataformas suportadas).
   - **`app-play-release.apk`** — Edição compatível com as políticas da Google Play / Galaxy Store (sem suporte a links do YouTube e sem remoção de marca d'água).
   - Caso haja builds separados por arquitetura, celulares modernos utilizam **`arm64-v8a`**; na dúvida, baixe a versão **`universal`**.

### 2. Instalar no celular Android

> **Requisitos:** Android 11 ou superior (`minSdk 30`).

1. Abra o arquivo `.apk` baixado pelo navegador ou pelo gerenciador de arquivos do seu aparelho.
2. Se o Android exibir o aviso de segurança pela primeira vez, toque em **Configurações** e ative **Permitir desta fonte** (*Instalar apps desconhecidos*) para o navegador ou gerenciador de arquivos utilizado.
3. Volte e toque em **Instalar**.
4. Ao abrir o FPtube pela primeira vez, leia e aceite os Termos de Uso e a Política de Privacidade para começar.

> **Dica:** O FPtube **não solicita permissão de acesso a todos os arquivos** nem permissão de armazenamento. Os downloads são salvos automaticamente nas pastas públicas do sistema (`Movies/FPtube`, `Music/FPtube`, `Pictures/FPtube` e `Downloads/FPtube`) via `MediaStore`.

---

## Principais Recursos

- **Download de vídeos, áudios e mídias** em múltiplas qualidades e formatos.
- **Compartilhamento rápido:** compartilhe links diretamente de outros apps para abrir o popup transparente de download do FPtube.
- **Motor nativo em Kotlin:** download segmentado com suporte a retomada, limite de velocidade configurável e fila de downloads simultâneos.
- **Player integrado:** reproduza seus vídeos localmente com Media3 (ExoPlayer) diretamente da aba **Downloads**.
- **Interface moderna:** construído com Jetpack Compose + Material 3, com suporte a tema Claro, Escuro ou Padrão do Sistema e múltiplos idiomas.

### Plataformas Suportadas

- TikTok, Instagram (Reels, Posts, Stories), Facebook (Watch, Reels, Vídeos), Twitter / X, Snapchat (Spotlight), Pinterest, SoundCloud, Dailymotion, Vimeo, Reddit, Twitch (VODs, Clips), Bluesky, VK, OK.ru, Telegram (links públicos), Kwai e SnackVideo.
- **YouTube (Vídeos, Shorts, Live):** disponível exclusivamente na edição **`foss`**.

---

## Privacidade e Segurança

O FPtube segue o princípio do **menor privilégio**:

- **Zero permissões de armazenamento:** utiliza 100% Scoped Storage (`MediaStore`), sem `MANAGE_EXTERNAL_STORAGE` ou `READ/WRITE_EXTERNAL_STORAGE`.
- **Notificações sob demanda:** a permissão `POST_NOTIFICATIONS` (Android 13+) é solicitada apenas no momento em que você inicia um download.
- **Sem telemetria em nuvem:** todos os logs de diagnóstico permanecem exclusivamente locais no dispositivo.
- **Conexões seguras:** tráfego restrito a HTTPS (`network_security_config.xml`) e `android:allowBackup="false"`.
- **Sem carregamento dinâmico de binários:** nenhum código executável externo é baixado ou executado em tempo de execução.

---

## Edições (Product Flavors)

| Edição (`flavor`) | Público-alvo | YouTube | Remoção de marca d'água |
| :--- | :--- | :---: | :---: |
| **`foss`** | Distribuição direta (GitHub Releases, F-Droid, Uptodown) | Sim | Sim |
| **`play`** | Google Play Store / Samsung Galaxy Store | Não | Não |

---

## Compilar a partir do código-fonte

### Pré-requisitos
- **Android Studio** atualizado ou **JDK 17** + Android SDK (API 37).

### Passos

```bash
git clone https://github.com/mateusrech255-sketch/FPtube.git
cd FPtube
```

Gerar APK de debug (`foss` ou `play`):
```bash
./gradlew :app:assembleFossDebug
# ou
./gradlew :app:assemblePlayDebug
```

Gerar APK de release (opcionalmente crie um arquivo `keystore.properties` na raiz do projeto com `storeFile`, `storePassword`, `keyAlias` e `keyPassword` para assinatura):
```bash
./gradlew :app:assembleFossRelease
# ou
./gradlew :app:assemblePlayRelease
```

Os APKs gerados ficam em `app/build/outputs/apk/<flavor>/<buildType>/`.

---

## Aviso Legal e Licença

O FPtube é uma ferramenta de uso pessoal. Você é responsável por respeitar os direitos autorais e os termos de serviço das plataformas das quais baixa conteúdo.

Distribuído sob a licença **MIT**. Consulte o arquivo [LICENSE](LICENSE) para mais detalhes.
