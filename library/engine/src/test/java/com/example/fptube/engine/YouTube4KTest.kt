package br.com.fpagency.fptube.engine

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Test

class YouTube4KTest {

    private val testUrls = listOf(
        "https://www.youtube.com/watch?v=LXb3EKWsInQ", // Tears of Steel 4K
        "https://www.youtube.com/watch?v=aqz-KE-bpKQ", // Big Buck Bunny 4K
        "https://www.youtube.com/watch?v=jNQXAC9IVRw", // Me at the zoo
        "https://www.youtube.com/watch?v=9bZkp7q19f0", // Gangnam Style
        "https://www.youtube.com/watch?v=kJQP7kiw5Fk", // Despacito
        "https://www.youtube.com/watch?v=SqcY0GlETPk", // Sintel 4K
        "https://www.youtube.com/watch?v=1La4QzGeaaQ", // Peru 4K
        "https://www.youtube.com/watch?v=09R8_2nJtjg", // Japan 4K
        "https://www.youtube.com/watch?v=C0DPdy98e4c", // Costa Rica 4K
        "https://www.youtube.com/watch?v=Bey4XXJAqS8"  // Dubai 4K
    )

    @Test
    fun test10RandomYouTubeUrlsForHighResAnd4K() = runBlocking {
        var successCount = 0
        var directExtractionCount = 0
        var totalFormatsFound = 0
        var maxResFound = 0

        for ((index, url) in testUrls.withIndex()) {
            println("Testando URL ${index + 1}: $url")
            val result = YoutubeDLUtils.fetchVideoFormats(url, false)
            if (result is EngineOperationResult.Success) {
                successCount++
                val info = result.data
                val formats = info.formats ?: emptyList()
                totalFormatsFound += formats.size
                val hasDirectMedia = formats.any {
                    !it.url.isNullOrBlank() &&
                        !it.url.contains("youtube.com/watch") &&
                        !it.url.contains("youtu.be/")
                }
                if (hasDirectMedia) {
                    directExtractionCount++
                }
                val maxH = formats.maxOfOrNull { it.height } ?: 0
                if (maxH > maxResFound) {
                    maxResFound = maxH
                }
                println(" -> Sucesso! client=${info.extractor} | Título: '${info.title}' | Formatos: ${formats.size} | Direct: $hasDirectMedia | Maior Resolução: ${maxH}p")
                assertTrue("Vídeo ${index + 1} deve ter formatos", formats.isNotEmpty())
            } else {
                println(" -> Falha ao extrair formatos para $url")
            }
        }

        println("=== RESUMO DOS TESTES 4K/HD ===")
        println("URLs testadas com sucesso: $successCount / ${testUrls.size}")
        println("URLs com stream direto extraído: $directExtractionCount / ${testUrls.size}")
        println("Total de formatos extraídos: $totalFormatsFound")
        println("Maior resolução encontrada: ${maxResFound}p")

        assertTrue("Pelo menos 8 de 10 URLs devem retornar com sucesso", successCount >= 8)
        assertTrue("Pelo menos 8 de 10 URLs devem extrair URLs de mídia diretas reais (não Fallback)", directExtractionCount >= 8)
        assertTrue("A maior resolução encontrada deve ser >= 1080p (Full HD / 4K)", maxResFound >= 1080)
    }

    @Test
    fun testResolveYouTubeStreamAndClientFallback() = runBlocking {
        val url = "https://www.youtube.com/watch?v=dQw4w9WgXcQ"
        val primary = YoutubeDLUtils.resolveYouTubeStream(
            originalUrl = url,
            preferredFormatId = "137",
            downloadType = "video",
            forceRefresh = true
        )
        assertTrue("Stream primário deve resolver URL direta", primary != null && primary.mediaUrl.contains("googlevideo.com"))
        assertTrue("Áudio complementar deve ser resolvido para formato adaptativo 137", !primary!!.audioUrl.isNullOrBlank())

        val rotated = YoutubeDLUtils.resolveYouTubeStream(
            originalUrl = url,
            preferredFormatId = "137",
            downloadType = "video",
            forceRefresh = true,
            excludeClient = primary.clientName
        )
        assertTrue("Fallback excluindo ${primary.clientName} deve resolver via outro cliente", rotated != null && rotated.mediaUrl.contains("googlevideo.com"))
        assertTrue("Cliente alternativo deve ser diferente do excluído", rotated!!.clientName != primary.clientName)
        assertTrue("User-Agent deve corresponder ao cliente alternativo", rotated.userAgent == YoutubeDLUtils.userAgentForClient(rotated.clientName))
    }

    @Test
    fun testLongYouTubeVideoTailSegmentDoesNotReturn403() = runBlocking {
        // Regressão para "HTTP 403 no segmento 22": clientes móveis sem PO Token falham após os primeiros segmentos.
        val url = "https://www.youtube.com/watch?v=aqz-KE-bpKQ"
        val stream = YoutubeDLUtils.resolveYouTubeStream(
            originalUrl = url,
            preferredFormatId = "yt_1080p",
            downloadType = "video",
            forceRefresh = true
        )
        assertTrue("Stream 1080p deve ser resolvido com URL direta", stream != null && stream.mediaUrl.contains("googlevideo.com"))

        val clen = DownloadEngine.CLEN_REGEX.find(stream!!.mediaUrl)?.groupValues?.get(1)?.toLongOrNull() ?: 0L
        assertTrue("Stream 1080p deve possuir clen > 50MB (atual=$clen)", clen > 50L * 1024L * 1024L)

        val baseUrl = SegmentedDownloader.stripRangeParam(stream.mediaUrl)
        val sep = if (baseUrl.contains("?")) "&" else "?"
        val tailStart = clen - 1024L
        val tailEnd = clen - 1L
        val opened = NetworkSecurityUtils.openSafeConnectionWithRedirects(
            startUrl = "${baseUrl}${sep}range=$tailStart-$tailEnd",
            connectTimeoutMs = 10000,
            readTimeoutMs = 10000,
            headers = mapOf("User-Agent" to stream.userAgent)
        )
        try {
            assertTrue("Conexão para segmento final deve abrir", opened != null)
            val code = opened!!.second.responseCode
            assertTrue("Segmento final deve retornar 200/206 sem HTTP 403 (client=${stream.clientName}, HTTP=$code)", code in 200..299)
        } finally {
            opened?.second?.disconnect()
        }
    }
}
