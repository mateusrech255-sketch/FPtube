package br.com.fpagency.fptube.engine

import android.content.Context
import br.com.fpagency.fptube.core.AppLogger
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Configuração declarativa do motor em Kotlin puro.
 * Contém apenas parâmetros de rede, User-Agents e limites de segmentação — nunca código executável.
 */
data class EngineRulesConfig(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val rulesVersion: String = DEFAULT_RULES_VERSION,
    val desktopUserAgent: String = DEFAULT_UA_DESKTOP,
    val mobileUserAgent: String = DEFAULT_UA_MOBILE,
    val visionOsUserAgent: String = DEFAULT_UA_VISIONOS,
    val acceptLanguage: String = DEFAULT_ACCEPT_LANGUAGE,
    val pipedFallbackHost: String = DEFAULT_PIPED_HOST,
    val innerTubeAndroidVersion: String = DEFAULT_INNERTUBE_ANDROID_VERSION,
    val segmentedMinSizeBytes: Long = DEFAULT_SEGMENTED_MIN_SIZE_BYTES,
    val segmentedChunkSizeBytes: Long = DEFAULT_SEGMENTED_CHUNK_SIZE_BYTES,
    val segmentedMaxConnections: Int = DEFAULT_SEGMENTED_MAX_CONNECTIONS
) {
    companion object {
        const val CURRENT_SCHEMA_VERSION = 1
        const val DEFAULT_RULES_VERSION = "2026.11.22-offline"
        const val DEFAULT_UA_DESKTOP =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/143.0.0.0 Safari/537.36"
        const val DEFAULT_UA_MOBILE =
            "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/127.0.0.0 Mobile Safari/537.36"
        const val DEFAULT_UA_VISIONOS =
            "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/18.0 Safari/605.1.15"
        const val DEFAULT_ACCEPT_LANGUAGE = "pt-BR,pt;q=0.9,en-US;q=0.8,en;q=0.7"
        const val DEFAULT_PIPED_HOST = "https://pipedapi.kavin.rocks"
        const val DEFAULT_INNERTUBE_ANDROID_VERSION = "17.31.35"
        const val DEFAULT_SEGMENTED_MIN_SIZE_BYTES = 2L * 1024L * 1024L // 2 MB
        const val DEFAULT_SEGMENTED_CHUNK_SIZE_BYTES = 4L * 1024L * 1024L // 4 MB
        const val DEFAULT_SEGMENTED_MAX_CONNECTIONS = 6

        val DEFAULT = EngineRulesConfig()
    }
}

/**
 * Gerencia a atualização automática segura das regras declarativas do motor via HTTPS (JSON puro),
 * com fallback 100% offline e validação estrita de schema/integridade.
 * Nenhum binário, script ou código executável é baixado ou carregado dinamicamente.
 */
@Singleton
class EngineConfigUpdater @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val updateMutex = Mutex()
    private val rulesFile = File(context.noBackupFilesDir, "engine_rules.json")
    private val metaFile = File(context.noBackupFilesDir, "engine_rules_meta.json")

    @Volatile
    var currentConfig: EngineRulesConfig = EngineRulesConfig.DEFAULT
        private set

    init {
        YoutubeDLConfig.applyRules(currentConfig)
    }

    companion object {
        /**
         * Endpoint HTTPS configurável para manifesto JSON de regras do motor.
         * Deixe vazio para operar 100% offline usando os padrões embutidos.
         * Exemplo futuro: "https://fpagency.com.br/fptube/engine-rules.json"
         */
        const val DEFAULT_RULES_MANIFEST_URL: String = ""

        private const val MAX_RULES_BYTES = 256 * 1024 // 256 KB máximo
        private const val UPDATE_INTERVAL_MS = 24L * 60L * 60L * 1000L // 24h
        private val VERSION_REGEX = Regex("""^[a-zA-Z0-9._-]{1,64}$""")

        /**
         * Faz o parse e validação estrita de schema do JSON de regras.
         * Retorna null se o JSON for inválido, violar limites numéricos ou usar host inseguro.
         */
        fun parseAndValidateRulesJson(rawJson: String): EngineRulesConfig? {
            if (rawJson.isBlank()) return null
            return try {
                val json = JSONObject(rawJson)
                val schema = json.optInt("schemaVersion", -1)
                if (schema != EngineRulesConfig.CURRENT_SCHEMA_VERSION) return null

                val rulesVersion = json.optString("rulesVersion", "").trim()
                if (!VERSION_REGEX.matches(rulesVersion)) return null

                // Verificação opcional de integridade SHA-256 dos campos principais se presente
                val expectedDigest = json.optString("configSha256", "").trim().lowercase()

                val desktopUa = json.optString("desktopUserAgent", EngineRulesConfig.DEFAULT_UA_DESKTOP).trim()
                val mobileUa = json.optString("mobileUserAgent", EngineRulesConfig.DEFAULT_UA_MOBILE).trim()
                val visionUa = json.optString("visionOsUserAgent", EngineRulesConfig.DEFAULT_UA_VISIONOS).trim()
                val acceptLang = json.optString("acceptLanguage", EngineRulesConfig.DEFAULT_ACCEPT_LANGUAGE).trim()
                val pipedHost = json.optString("pipedFallbackHost", EngineRulesConfig.DEFAULT_PIPED_HOST).trim().trimEnd('/')
                val innerTubeVer = json.optString("innerTubeAndroidVersion", EngineRulesConfig.DEFAULT_INNERTUBE_ANDROID_VERSION).trim()

                if (desktopUa.length !in 10..512 || mobileUa.length !in 10..512 || visionUa.length !in 10..512) return null
                if (acceptLang.length !in 2..128) return null
                if (!VERSION_REGEX.matches(innerTubeVer)) return null
                if (!NetworkSecurityUtils.isSafeExternalUrl(pipedHost, requireHttps = true, resolveDns = false)) {
                    return null
                }

                val minSize = json.optLong("segmentedMinSizeBytes", EngineRulesConfig.DEFAULT_SEGMENTED_MIN_SIZE_BYTES)
                    .coerceIn(512L * 1024L, 32L * 1024L * 1024L)
                val chunkSize = json.optLong("segmentedChunkSizeBytes", EngineRulesConfig.DEFAULT_SEGMENTED_CHUNK_SIZE_BYTES)
                    .coerceIn(512L * 1024L, 16L * 1024L * 1024L)
                val maxConns = json.optInt("segmentedMaxConnections", EngineRulesConfig.DEFAULT_SEGMENTED_MAX_CONNECTIONS)
                    .coerceIn(1, 8)

                if (expectedDigest.isNotEmpty()) {
                    val payloadToHash = "$schema|$rulesVersion|$desktopUa|$mobileUa|$pipedHost|$innerTubeVer|$minSize|$chunkSize|$maxConns"
                    val computed = sha256Hex(payloadToHash)
                    if (computed != expectedDigest) {
                        return null
                    }
                }

                EngineRulesConfig(
                    schemaVersion = schema,
                    rulesVersion = rulesVersion,
                    desktopUserAgent = desktopUa,
                    mobileUserAgent = mobileUa,
                    visionOsUserAgent = visionUa,
                    acceptLanguage = acceptLang,
                    pipedFallbackHost = pipedHost,
                    innerTubeAndroidVersion = innerTubeVer,
                    segmentedMinSizeBytes = minSize,
                    segmentedChunkSizeBytes = chunkSize,
                    segmentedMaxConnections = maxConns
                )
            } catch (_: Exception) {
                null
            }
        }

        private fun sha256Hex(input: String): String {
            val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
            return bytes.joinToString("") { "%02x".format(it) }
        }
    }

    suspend fun loadCachedOrDefault(): EngineRulesConfig = withContext(Dispatchers.IO) {
        updateMutex.withLock {
            if (rulesFile.exists() && rulesFile.length() in 1..MAX_RULES_BYTES.toLong()) {
                val cached = runCatching { parseAndValidateRulesJson(rulesFile.readText(Charsets.UTF_8)) }.getOrNull()
                if (cached != null) {
                    currentConfig = cached
                    YoutubeDLConfig.applyRules(cached)
                    return@withContext cached
                } else {
                    rulesFile.delete()
                }
            }
            currentConfig = EngineRulesConfig.DEFAULT
            YoutubeDLConfig.applyRules(currentConfig)
            currentConfig
        }
    }

    suspend fun checkAndUpdateIfDue(
        manifestUrl: String = DEFAULT_RULES_MANIFEST_URL,
        force: Boolean = false
    ): Boolean = withContext(Dispatchers.IO) {
        val targetUrl = manifestUrl.trim()
        if (targetUrl.isEmpty()) {
            // Modo 100% offline quando nenhum endpoint remoto estiver configurado
            return@withContext false
        }

        if (!NetworkSecurityUtils.isSafeExternalUrl(targetUrl, requireHttps = true)) {
            AppLogger.w("URL de atualização de regras rejeitada (HTTPS obrigatório): $targetUrl", "EngineConfigUpdater")
            return@withContext false
        }

        updateMutex.withLock {
            val now = System.currentTimeMillis()
            if (!force && !isUpdateDue(now)) {
                return@withContext false
            }

            var connection: HttpURLConnection? = null
            try {
                val opened = NetworkSecurityUtils.openSafeConnectionWithRedirects(
                    startUrl = targetUrl,
                    maxRedirects = 3,
                    connectTimeoutMs = 5000,
                    readTimeoutMs = 8000,
                    requireHttps = true,
                    headers = mapOf(
                        "Accept" to "application/json",
                        "User-Agent" to currentConfig.mobileUserAgent
                    ),
                    preserveCookies = false
                ) ?: return@withContext false

                connection = opened.second
                val code = connection.responseCode
                recordCheckTimestamp(now)

                if (code != HttpURLConnection.HTTP_OK) {
                    return@withContext false
                }

                val contentType = connection.contentType?.lowercase() ?: ""
                if (contentType.contains("text/html")) {
                    return@withContext false
                }

                val rawJson = connection.inputStream.use {
                    NetworkSecurityUtils.readBoundedText(it, maxBytes = MAX_RULES_BYTES)
                }

                val validated = parseAndValidateRulesJson(rawJson)
                if (validated == null) {
                    AppLogger.w("Manifesto de regras remoto rejeitado na validação de schema", "EngineConfigUpdater")
                    return@withContext false
                }

                val changed = validated.rulesVersion != currentConfig.rulesVersion
                val tmpFile = File(rulesFile.parentFile, "${rulesFile.name}.tmp")
                tmpFile.writeText(rawJson, Charsets.UTF_8)
                if (tmpFile.renameTo(rulesFile)) {
                    currentConfig = validated
                    YoutubeDLConfig.applyRules(validated)
                    AppLogger.i("Regras do motor atualizadas para ${validated.rulesVersion}", "EngineConfigUpdater")
                } else {
                    tmpFile.delete()
                }
                changed
            } catch (e: Exception) {
                AppLogger.w("Falha ao checar atualização de regras (mantendo fallback offline): ${e.message}", "EngineConfigUpdater")
                false
            } finally {
                connection?.disconnect()
            }
        }
    }

    private fun isUpdateDue(nowMs: Long): Boolean {
        if (!metaFile.exists()) return true
        return try {
            val json = JSONObject(metaFile.readText(Charsets.UTF_8))
            val lastCheck = json.optLong("lastCheckMs", 0L)
            (nowMs - lastCheck) >= UPDATE_INTERVAL_MS
        } catch (_: Exception) {
            true
        }
    }

    private fun recordCheckTimestamp(nowMs: Long) {
        runCatching {
            val json = JSONObject().apply { put("lastCheckMs", nowMs) }
            metaFile.writeText(json.toString(), Charsets.UTF_8)
        }
    }
}
