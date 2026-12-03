package com.example.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import com.example.model.AdvisorMessage
import com.example.model.GeminiSpaceAnalysisResult
import com.example.model.ImplementationStep
import com.example.model.MeasurementUnit
import com.example.model.ProposalType
import com.example.model.ShowcaseProposal
import com.example.model.SpatialZone
import com.example.model.UploadedItem
import com.example.model.ZoneIconType
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

private const val TAG = "MakaniAiRepository"
private const val PRIMARY_MODEL_NAME = "gemini-4-hydrogen"
private const val FALLBACK_MODEL_NAME = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val MAX_BITMAP_DIMENSION_PX = 1024

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class MakaniAiRepository(
    private val context: Context,
) {
    private val spaceAnalysisSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "matchPercentage" to Schema.integer(description = "Overall architectural suitability score from 75 to 99"),
                "heroTitle" to Schema.string(description = "Short Arabic title for the recommended space layout"),
                "summary" to Schema.string(description = "Concise Arabic architectural explanation of lighting, flow, and display capacity"),
                "areaEstimate" to Schema.string(description = "Estimated usable area formatted with the requested unit, e.g. 14.7 م²"),
                "efficiencyPercentage" to Schema.integer(description = "Space utilization efficiency percentage from 65 to 98"),
                "zones" to Schema.array(
                    description = "Exactly 3 spatial display or work zones tailored to the space and items",
                    items = Schema.obj(
                        properties = mapOf(
                            "title" to Schema.string(description = "Arabic zone title"),
                            "metric" to Schema.string(description = "Short measurement or specification, e.g. 3.2 م or 3000K"),
                            "description" to Schema.string(description = "Arabic engineering description of this zone"),
                            "iconType" to Schema.enumeration(
                                values = listOf("SHELVES", "STOREFRONT", "WALK", "WINDOW", "LAMP", "PARK", "DESK"),
                                description = "Icon category matching the zone purpose",
                            ),
                        ),
                    ),
                ),
                "implementationSteps" to Schema.array(
                    description = "3 to 4 actionable Arabic setup steps incorporating the user's items",
                    items = Schema.string(),
                ),
            ),
        )
    }

    private val systemPrompt = content {
        text(
            "أنت مهندس معماري ومصمم مساحات تجارية في تطبيق مكاني. " +
                "تقدم تحليلات عملية ومحددة باللغة العربية الفصحى الواضحة لاستغلال المساحات الداخلية والخارجية والمكاتب وتحويلها إلى فاتارين عرض أو بيئات عمل جذابة. " +
                "التزم بدقة بالأبعاد والمقاسات والقطع المرفوعة من المستخدم."
        )
    }

    private fun structuredConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = spaceAnalysisSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun chatConfig(level: ThinkingLevel) = generationConfig {
        maxOutputTokens = 2048
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryStructuredModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL_NAME,
            generationConfig = structuredConfig(ThinkingLevel.LOW),
            systemInstruction = systemPrompt,
        )
    }

    private val fallbackStructuredModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL_NAME,
            generationConfig = structuredConfig(ThinkingLevel.MINIMAL),
            systemInstruction = systemPrompt,
        )
    }

    private val primaryChatModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL_NAME,
            generationConfig = chatConfig(ThinkingLevel.LOW),
            systemInstruction = systemPrompt,
        )
    }

    private val fallbackChatModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL_NAME,
            generationConfig = chatConfig(ThinkingLevel.MINIMAL),
            systemInstruction = systemPrompt,
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun analyzeSpace(
        proposal: ShowcaseProposal,
        uploadedItems: List<UploadedItem>,
        measurementUnit: MeasurementUnit,
        alternativeLayout: Boolean,
        onPartialProgress: (Int) -> Unit = {},
    ): GeminiSpaceAnalysisResult {
        val spaceBitmap = loadBitmapSafely(proposal.beforeImageUrl)
        val itemBitmaps = uploadedItems
            .take(2)
            .mapNotNull { item -> loadBitmapSafely(item.localUriString ?: item.imageUrl) }

        val itemsDescription = if (uploadedItems.isEmpty()) {
            "لا توجد قطع مضافة بعد؛ اقترح وحدات عرض قياسية مناسبة للمساحة."
        } else {
            uploadedItems.joinToString("\n") { item ->
                "- ${item.name} (${item.dimensions}, الفئة: ${item.category.name})"
            }
        }

        val targetKindLabel = when (proposal.type) {
            ProposalType.INDOOR_SHOWCASE -> "فاترينة عرض تجارية داخلية"
            ProposalType.OUTDOOR_SHOWCASE -> "فاترينة عرض خارجية وواجهة شارع"
            ProposalType.HOME_OFFICE -> "مكتب عمل هادئ واستغلال عملي للمساحة"
        }

        val layoutDirective = if (alternativeLayout) {
            "مهم: قدّم توزيعاً هندسياً بديلاً ومبتكراً يختلف عن التوزيع التقليدي (مثل جزيرة عرض مركزية أو مسار عرض مختلف) مع أبعاد وإضاءة محدثة."
        } else {
            "قدّم أفضل توزيع هندسي متوازن يبرز القطع المتوفرة ويستغل الإضاءة وحركة الزوار."
        }

        val promptContent = content {
            spaceBitmap?.let { image(it) }
            itemBitmaps.forEach { image(it) }
            text(
                """
                حلّل المساحة المستهدفة: $targetKindLabel (${proposal.title}).
                وحدة القياس المطلوبة في المخرجات: ${measurementUnit.displayName}.
                $layoutDirective

                القطع والأثاث المتوفر للدمج:
                $itemsDescription

                أرجع كائن JSON مطابقاً للمخطط المحدد يحتوي على نسبة الملاءمة، عنواناً مختصراً، ملخصاً هندسياً، تقدير المساحة، كفاءة الاستغلال، 3 مناطق عرض/عمل محددة بدقة، و3 إلى 4 خطوات تنفيذ عملية.
                """.trimIndent()
            )
        }

        val jsonString = runWithFallback(
            primary = primaryStructuredModel,
            fallback = fallbackStructuredModel,
        ) { model ->
            val buffer = StringBuilder()
            var chunkCount = 0
            model.generateContentStream(promptContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    chunkCount++
                    onPartialProgress(chunkCount)
                }
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("لم يُرجع نموذج الذكاء الاصطناعي بيانات صالحة للتحليل.")
        }

        val json = JSONObject(jsonString)
        val matchPct = json.optInt("matchPercentage", proposal.matchPercentage).coerceIn(70, 99)
        val heroTitle = json.optString("heroTitle").ifBlank { proposal.title }
        val summary = json.optString("summary").ifBlank { proposal.shortDescription }
        val defaultArea = if (measurementUnit == MeasurementUnit.METRIC) "14.7 م²" else "158 ft²"
        val areaEstimate = json.optString("areaEstimate").ifBlank { defaultArea }
        val efficiencyPct = json.optInt("efficiencyPercentage", 88).coerceIn(60, 99)

        val zonesJson = json.getJSONArray("zones")
        val parsedZones = (0 until zonesJson.length()).map { idx ->
            val zObj = zonesJson.getJSONObject(idx)
            val rawIcon = zObj.optString("iconType", "SHELVES")
            val iconType = ZoneIconType.entries.find { it.name == rawIcon } ?: ZoneIconType.SHELVES
            SpatialZone(
                id = "${proposal.id}_ai_${UUID.randomUUID()}",
                title = zObj.optString("title"),
                metric = zObj.optString("metric"),
                description = zObj.optString("description"),
                iconType = iconType,
            )
        }
        if (parsedZones.isEmpty()) {
            throw IllegalStateException("لم يتضمن التحليل مناطق عرض مقترحة.")
        }

        val stepsJson = json.getJSONArray("implementationSteps")
        val parsedSteps = (0 until stepsJson.length()).mapIndexed { idx, _ ->
            ImplementationStep(
                id = "ai_step_${idx}_${UUID.randomUUID()}",
                text = stepsJson.getString(idx),
                isCompleted = false,
            )
        }

        return GeminiSpaceAnalysisResult(
            matchPercentage = matchPct,
            heroTitle = heroTitle,
            summary = summary,
            areaEstimate = areaEstimate,
            efficiencyPercentage = efficiencyPct,
            zones = parsedZones,
            implementationSteps = parsedSteps,
        )
    }

    suspend fun streamAdvisorReply(
        userQuestion: String,
        history: List<AdvisorMessage>,
        activeProposal: ShowcaseProposal,
        uploadedItems: List<UploadedItem>,
        onStreamingText: (String) -> Unit,
    ): String {
        val spaceBitmap = if (history.isEmpty()) loadBitmapSafely(activeProposal.beforeImageUrl) else null
        val itemsSummary = uploadedItems.joinToString("، ") { "${it.name} (${it.dimensions})" }
            .ifBlank { "لا توجد قطع مضافة حالياً" }
        val zonesSummary = activeProposal.zones.joinToString(" | ") { "${it.title} (${it.metric})" }

        val chatHistory = buildList<Content> {
            add(
                content("user") {
                    spaceBitmap?.let { image(it) }
                    text(
                        "سياق المساحة الحالية في تطبيق مكاني: التصميم (${activeProposal.title}) بنسبة ملاءمة ${activeProposal.matchPercentage}%، " +
                            "المناطق: [$zonesSummary]، والقطع المتوفرة: [$itemsSummary]."
                    )
                }
            )
            add(
                content("model") {
                    text("ممتاز، لقد اطلعت على تفاصيل مساحتك والقطع المتوفرة. تفضل بسؤالك حول الإضاءة أو توزيع الرفوف أو استغلال المساحة.")
                }
            )
            history.forEach { msg ->
                add(content(if (msg.isUser) "user" else "model") { text(msg.text) })
            }
        }

        val reply = runWithFallback(
            primary = primaryChatModel,
            fallback = fallbackChatModel,
        ) { model ->
            val chat = model.startChat(history = chatHistory)
            val accumulated = StringBuilder()
            chat.sendMessageStream(userQuestion).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onStreamingText(accumulated.toString())
                }
            }
            accumulated.toString()
        }

        if (reply.isBlank()) {
            throw IllegalStateException("لم يتم استلام رد من المستشار الذكي.")
        }
        return reply
    }

    private suspend fun loadBitmapSafely(source: String?): Bitmap? = withContext(Dispatchers.IO) {
        if (source.isNullOrBlank()) return@withContext null
        try {
            val rawBytes = when {
                source.startsWith("content://") || source.startsWith("file://") -> {
                    val uri = Uri.parse(source)
                    context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                }
                source.startsWith("http://") || source.startsWith("https://") -> {
                    val connection = (URL(source).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 4_000
                        readTimeout = 4_000
                        instanceFollowRedirects = true
                    }
                    try {
                        if (connection.responseCode in 200..299) {
                            connection.inputStream.use { it.readBytes() }
                        } else {
                            null
                        }
                    } finally {
                        connection.disconnect()
                    }
                }
                else -> null
            } ?: return@withContext null

            val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, boundsOptions)
            val sampleSize = calculateInSampleSize(
                width = boundsOptions.outWidth,
                height = boundsOptions.outHeight,
                maxDimension = MAX_BITMAP_DIMENSION_PX,
            )
            val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOptions)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Unable to decode image for multimodal prompt: $source", e)
            null
        }
    }

    private fun calculateInSampleSize(width: Int, height: Int, maxDimension: Int): Int {
        var inSampleSize = 1
        if (height > maxDimension || width > maxDimension) {
            var halfHeight = height / 2
            var halfWidth = width / 2
            while (halfHeight / inSampleSize >= maxDimension && halfWidth / inSampleSize >= maxDimension) {
                inSampleSize *= 2
            }
        }
        return inSampleSize.coerceAtLeast(1)
    }
}
