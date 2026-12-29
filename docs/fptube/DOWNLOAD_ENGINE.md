# Motor de Downloads — FPtube

Módulos envolvidos: `:library:engine` (`br.com.fpagency.fptube.engine`) e `:feature:download` (`br.com.fpagency.fptube.download`).

## Arquitetura de Transferência

```mermaid
flowchart LR
    UI["SearchScreen / ShareScreen"] --> VM["SearchViewModel"]
    VM --> Repo["DownloadRepository (Room)"]
    VM --> DM["DownloadManager (WorkManager)"]
    DM --> W["DownloadWorker"]
    W --> Coord["DownloadTransferCoordinator (1..50 slots, max 24 HTTP)"]
    Coord --> Eng["DownloadEngine.executeWithStats"]
    Eng --> Seg["SegmentedDownloader"]
    Seg --> BW["BandwidthController (64 kbps..100 Mbps / Ilimitado)"]
    Seg --> Net["NetworkSecurityUtils (HTTPS + Anti-SSRF)"]
    Eng --> FM["FileMover (SAF / MediaStore IS_PENDING)"]
```

## Principais Componentes

- **`PlatformDetector`**: identificação síncrona e normalização de URL (remove `si=`, `utm_`, `fbclid=`, `ref=`).
- **`EngineManager`**: cache `LruCache` (50 entradas, TTL 10 min) e aplicação de `EnginePolicyHolder` (`foss` vs `play`).
- **`SegmentedDownloader`**: sondagem de suporte a `Range: bytes=0-0` / `clen=`, pré-verificação de cauda (1 KB) em `googlevideo.com`, escrita em `RandomAccessFile`, persistência de progresso em arquivo `.seg` (JSON), retry com backoff por segmento (até 3 tentativas), fail-fast em HTTP 403/410 e pré-validação de espaço via `StatFs` (+16 MB margem de segurança).
- **`DownloadTransferCoordinator`**: fila FIFO suspensa (coroutines `CompletableDeferred` + `Mutex`) respeitando `SettingsManager.simultaneousDownloads` (`1..50`) e limitando conexões segmentadas por download para respeitar `MAX_GLOBAL_HTTP_CONNECTIONS = 24`.
- **`BandwidthController`**: token-bucket global compartilhado entre downloads ativos, atualizado dinamicamente ao alterar `speedLimit` em Configurações (`64 kbps` a `100 Mbps` ou `Ilimitado`).

## Divergências Auditadas e Corrigidas

1. `simultaneousDownloads` antes era apenas salvo no DataStore sem ser lido pelo motor → agora governado pelo `DownloadTransferCoordinator`.
2. `downloadedSize` e `totalSize` não eram persistidos durante a transferência → agora atualizados via `executeWithStats` (throttle de 1 s no Room).
3. Arquivos `.part`/`.seg` eram apagados em `FAILED` → agora preservados em `PAUSED` e falhas transitórias, sendo removidos apenas em `CANCELLED`, `COMPLETED` ou limpeza de órfãos (>24h).
