package io.appfactory.plumbarc.platform

import io.appfactory.plumbarc.domain.model.AdvisorRequest
import io.appfactory.plumbarc.domain.model.AdvisorResponse

/**
 * Dual-flavor Pro AI Carpentry & Slope Troubleshooter contract.
 * - `src/play/`: Firebase AI Logic (Gemini) with automatic deterministic local fallback
 *   when `google-services.json` is not provisioned or offline.
 * - `src/foss/`: 100% offline rule-based Smart Heuristic Engine (zero GMS / Firebase).
 */
interface AiAdvisorRepository {
    val isCloudAiAvailable: Boolean

    suspend fun advise(request: AdvisorRequest): AdvisorResponse
}
