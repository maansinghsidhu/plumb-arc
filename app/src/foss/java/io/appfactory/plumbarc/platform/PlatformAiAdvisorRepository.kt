package io.appfactory.plumbarc.platform

import android.content.Context
import io.appfactory.plumbarc.domain.engine.OfflineCarpentryAdvisor
import io.appfactory.plumbarc.domain.model.AdvisorRequest
import io.appfactory.plumbarc.domain.model.AdvisorResponse
import io.appfactory.plumbarc.domain.model.AdvisorTextKey

/**
 * 100% offline FOSS Smart Heuristic Engine — zero Firebase, zero GMS, zero network calls.
 */
class PlatformAiAdvisorRepository(@Suppress("UNUSED_PARAMETER") context: Context) : AiAdvisorRepository {
    override val isCloudAiAvailable: Boolean = false

    override suspend fun advise(request: AdvisorRequest): AdvisorResponse = OfflineCarpentryAdvisor.advise(
        request = request,
        engineLabel = "PlumbArc Offline Heuristic (FOSS)",
        engineKey = AdvisorTextKey.ENGINE_FOSS_OFFLINE,
    )
}
