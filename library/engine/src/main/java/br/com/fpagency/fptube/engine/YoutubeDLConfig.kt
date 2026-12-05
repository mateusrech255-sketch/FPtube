package br.com.fpagency.fptube.engine

object YoutubeDLConfig {

    @Volatile
    private var activeRules: EngineRulesConfig = EngineRulesConfig.DEFAULT

    internal fun applyRules(rules: EngineRulesConfig) {
        activeRules = rules
    }

    fun getCurrentRules(): EngineRulesConfig = activeRules

    fun getUserAgent(platform: Platform): String {
        val rules = activeRules
        return if (platform == Platform.TIKTOK) rules.desktopUserAgent else rules.mobileUserAgent
    }

    fun getBaseOptions(platform: String? = null): Map<String, String> {
        val platformEnum = try {
            Platform.valueOf(platform ?: "UNKNOWN")
        } catch (_: Exception) {
            Platform.UNKNOWN
        }
        val ua = getUserAgent(platformEnum)

        return mutableMapOf(
            "User-Agent" to ua
        )
    }

    fun getExtraArgs(): List<Pair<String, String>> {
        return listOf(
            "Accept-Language" to activeRules.acceptLanguage
        )
    }
}
