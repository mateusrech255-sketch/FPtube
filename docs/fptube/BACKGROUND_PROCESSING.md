# Processamento em Segundo Plano — FPtube

## Orquestração com WorkManager

- **Inicialização customizada**: `AndroidManifest.xml` remove `WorkManagerInitializer` do `androidx-startup`; `FPtubeApplication` implementa `Configuration.Provider` com `HiltWorkerFactory` e `Executors.newFixedThreadPool(8)` para limitar threads nativas do WorkManager mesmo quando muitos downloads estão enfileirados.
- **Execução**: `DownloadManager.enqueueDownload(id)` cria `OneTimeWorkRequest` único (`ExistingWorkPolicy.REPLACE`, `OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST`).

## `DownloadWorker` (`CoroutineWorker`)

- Executa em `Dispatchers.IO`.
- Permanece em `QUEUED` até obter slot real no `DownloadTransferCoordinator` (`withTransferSlot`).
- Entra em `ForegroundInfo` com `ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC`, respeitando a restrição de Android 12+.
- Throttle de 1000 ms para atualização de progresso (`progress`, `downloadedSize`, `totalSize`, `speed`, `eta`) no Room e notificação.
- `PendingIntent`s criados com `PendingIntent.FLAG_IMMUTABLE`.
- Permissão `POST_NOTIFICATIONS` (Android 13+) solicitada **just-in-time** via `rememberNotificationPermissionGate` apenas ao iniciar download; se recusada, downloads continuam normalmente.
- No `finally` (`NonCancellable`), cancela o `processId` e apaga `.part`/`.seg` apenas quando `status == CANCELLED`, preservando retomada em `PAUSED` e falhas transitórias (`FAILED`).

## `DiagnosticViewModel`

Substituído polling infinito em background (`init { while(true) }`) por `flow { ... }.flowOn(Dispatchers.IO).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ...)`, garantindo consumo zero de CPU/I/O quando o usuário sai do Painel de Diagnóstico ou minimiza o app.
