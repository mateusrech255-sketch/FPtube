package br.com.fpagency.fptube.engine

/**
 * Política de distribuição por flavor (`play` vs `foss`) aplicada ao motor de extração.
 */
data class EngineDistributionPolicy(
    val allowYouTube: Boolean = true,
    val allowWatermarkRemoval: Boolean = true
)

object EnginePolicyHolder {
    @Volatile
    var current: EngineDistributionPolicy = EngineDistributionPolicy()
        private set

    fun configure(policy: EngineDistributionPolicy) {
        current = policy
    }
}
