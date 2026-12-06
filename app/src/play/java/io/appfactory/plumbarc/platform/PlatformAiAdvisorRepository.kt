package io.appfactory.plumbarc.platform

import android.content.Context
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import io.appfactory.plumbarc.domain.engine.OfflineCarpentryAdvisor
import io.appfactory.plumbarc.domain.model.AdvisorRequest
import io.appfactory.plumbarc.domain.model.AdvisorResponse
import io.appfactory.plumbarc.domain.model.AdvisorTextKey

/**
 * Play-flavor AI Carpentry & Slope Troubleshooter backed by Firebase AI Logic (Gemini).
 * Automatically falls back to the deterministic local heuristic preview engine when
 * `src/play/google-services.json` is not provisioned or when the device is offline.
 */
class PlatformAiAdvisorRepository(private val context: Context) : AiAdvisorRepository {
    companion object {
        private const val GEMINI_MODEL_NAME = "gemini-3.8-flash"
    }

    override val isCloudAiAvailable: Boolean
        get() = FirebaseApp.getApps(context).isNotEmpty()

    override suspend fun advise(request: AdvisorRequest): AdvisorResponse {
        if (!isCloudAiAvailable) {
            return OfflineCarpentryAdvisor.advise(
                request = request,
                engineLabel = "Local Workshop Heuristic (Offline)",
                engineKey = AdvisorTextKey.ENGINE_PLAY_LOCAL,
            )
        }

        val fallback =
            OfflineCarpentryAdvisor.advise(
                request = request,
                engineLabel = "Offline Fallback (Gemini Unavailable)",
                engineKey = AdvisorTextKey.ENGINE_PLAY_FALLBACK,
            )

        return runCatching {
            val model =
                Firebase
                    .ai(backend = GenerativeBackend.googleAI())
                    .generativeModel(modelName = GEMINI_MODEL_NAME)
            val prompt = buildPrompt(request)
            val responseText =
                model
                    .generateContent(prompt)
                    .text
                    ?.trim()
                    .orEmpty()
            if (responseText.isBlank()) {
                fallback
            } else {
                parseGeminiResponse(responseText, fallback)
            }
        }.getOrElse { fallback }
    }

    private fun buildPrompt(request: AdvisorRequest): String = buildString {
        appendLine("You are PlumbArc, an expert master carpenter and building code inspector.")
        appendLine("Task: ${request.queryType.label}")
        appendLine("Layout context: ${request.summaryContext}")
        if (request.userQuestion.isNotBlank()) {
            appendLine("User question: ${request.userQuestion}")
        }
        appendLine("Reply concisely with:")
        appendLine("VERDICT: <one crisp line>")
        appendLine("STEP: <3 to 4 actionable saw/code steps, each starting with STEP:>")
        appendLine("WARN: <0 to 2 code/safety warnings starting with WARN:>")
    }

    private fun parseGeminiResponse(text: String, fallback: AdvisorResponse): AdvisorResponse {
        val lines = text.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val verdict =
            lines
                .firstOrNull { it.startsWith("VERDICT:", ignoreCase = true) }
                ?.substringAfter(":")
                ?.trim()
                ?: lines.firstOrNull()
                ?: fallback.verdict
        val steps =
            lines
                .filter { it.startsWith("STEP:", ignoreCase = true) || it.startsWith("-") }
                .map {
                    it
                        .removePrefix("STEP:")
                        .removePrefix("step:")
                        .removePrefix("-")
                        .trim()
                }.filter { it.isNotEmpty() }
                .ifEmpty { listOf(text.take(400)) }
        val warnings =
            lines
                .filter { it.startsWith("WARN:", ignoreCase = true) }
                .map { it.substringAfter(":").trim() }
                .filter { it.isNotEmpty() }
        return AdvisorResponse(
            headline = fallback.headline,
            verdict = verdict,
            steps = steps,
            warnings = warnings,
            engineLabel = "Firebase AI Logic ($GEMINI_MODEL_NAME)",
            isLiveGemini = true,
        )
    }
}
