package app.lumen.widgets.ai

import app.lumen.widgets.data.model.AppSettings
import app.lumen.widgets.data.model.DeviceContextSnapshot
import app.lumen.widgets.data.model.ItemPriority
import app.lumen.widgets.data.model.WidgetConfig
import app.lumen.widgets.data.model.WidgetContentPayload
import app.lumen.widgets.data.model.WidgetItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

/**
 * REST client for the Gemini Interactions API (`POST /v1/interactions`).
 *
 * - Authenticates via `x-goog-api-key` header (never leaks key in URL query strings).
 * - Sets `store: false` when zero server retention is enabled (default ON).
 * - Uses strict structured JSON output via `response_format` (`type: "text"`, `mime_type: "application/json"`).
 * - Parses trailing `model_output` steps from the Interactions response envelope.
 */
class GeminiClient {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    suspend fun synthesizeWidget(
        apiKey: String,
        model: String,
        widgetConfig: WidgetConfig,
        snapshot: DeviceContextSnapshot,
        zeroRetention: Boolean = true
    ): Result<WidgetContentPayload> = withContext(Dispatchers.IO) {
        runCatching {
            require(apiKey.isNotBlank()) { "Missing Gemini API key." }
            val resolvedModel = model.ifBlank { AppSettings.DEFAULT_GEMINI_MODEL }

            val contextJson = json.encodeToString(snapshot)
            val requestBodyJson = buildRequestPayload(
                model = resolvedModel,
                widgetConfig = widgetConfig,
                contextJson = contextJson,
                zeroRetention = zeroRetention
            )

            val request = Request.Builder()
                .url(INTERACTIONS_ENDPOINT)
                .header("x-goog-api-key", apiKey.trim())
                .header("Content-Type", "application/json")
                .post(requestBodyJson.toRequestBody(JSON_MEDIA_TYPE))
                .build()

            httpClient.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val shortMsg = rawBody.take(240).ifBlank { response.message }
                    throw IllegalStateException("Gemini API HTTP ${response.code}: $shortMsg")
                }
                val outputText = extractOutputText(rawBody)
                    ?: throw IllegalStateException("Gemini response contained no model_output text.")
                parseWidgetPayload(outputText, resolvedModel)
            }
        }
    }

    fun buildRequestPayload(
        model: String,
        widgetConfig: WidgetConfig,
        contextJson: String,
        zeroRetention: Boolean
    ): String {
        val systemPrompt = buildString {
            appendLine("You are Lumen, a precision Android home-screen widget synthesizer.")
            appendLine("Distill the provided JSON device context (notifications, system settings, calendar, media, usage, custom REST APIs, and intent bridge payloads) into concise, glanceable, high-signal widget content strictly obeying the user's requirement.")
            appendLine("Rules:")
            appendLine("- Be ultra concise and scannable for a ${widgetConfig.layout.displayName} (${widgetConfig.layout.gridLabel}) widget.")
            appendLine("- headline: max 40 chars. summary: max 130 chars.")
            appendLine("- primaryMetric: max 10 chars (e.g. '82%', '25m', '3 Due', '23°C').")
            appendLine("- items: up to ${if (widgetConfig.layout.name == "HUB") 4 else 3} crisp items ranked by importance.")
            appendLine("- Never invent fake notifications or events not present in the context JSON.")
            appendLine("- If a data source is empty, focus gracefully on what IS present.")
        }

        val userInput = """
            Widget Name: ${widgetConfig.title}
            Widget Layout: ${widgetConfig.layout.displayName} (${widgetConfig.layout.gridLabel})
            Enabled Sources: ${widgetConfig.sources.joinToString(", ") { it.label }}
            User Requirement: ${widgetConfig.userPrompt}

            Live Device Context JSON:
            $contextJson
        """.trimIndent()

        val payload = buildJsonObject {
            put("model", model)
            put("store", !zeroRetention)
            put("system_instruction", systemPrompt)
            put("input", userInput)
            put("response_format", buildJsonObject {
                put("type", "text")
                put("mime_type", "application/json")
                put("schema", buildResponseSchema())
            })
        }
        return json.encodeToString(payload)
    }

    private fun buildResponseSchema(): JsonObject = buildJsonObject {
        put("type", "object")
        putJsonObject("properties") {
            putJsonObject("headline") { put("type", "string") }
            putJsonObject("summary") { put("type", "string") }
            putJsonObject("primaryMetric") { put("type", "string") }
            putJsonObject("primaryMetricLabel") { put("type", "string") }
            putJsonObject("secondaryMetric") { put("type", "string") }
            putJsonObject("secondaryMetricLabel") { put("type", "string") }
            putJsonObject("mood") {
                put("type", "string")
                put("enum", JsonArray(listOf("calm", "focus", "alert", "positive", "neutral", "night").map(::JsonPrimitive)))
            }
            putJsonObject("items") {
                put("type", "array")
                putJsonObject("items") {
                    put("type", "object")
                    putJsonObject("properties") {
                        putJsonObject("title") { put("type", "string") }
                        putJsonObject("meta") { put("type", "string") }
                        putJsonObject("priority") {
                            put("type", "string")
                            put("enum", buildJsonArray {
                                add(JsonPrimitive("HIGH"))
                                add(JsonPrimitive("MEDIUM"))
                                add(JsonPrimitive("LOW"))
                            })
                        }
                        putJsonObject("sourceTag") { put("type", "string") }
                        putJsonObject("deepLinkHint") { put("type", "string") }
                    }
                    put("required", buildJsonArray {
                        add(JsonPrimitive("title"))
                        add(JsonPrimitive("priority"))
                        add(JsonPrimitive("sourceTag"))
                    })
                }
            }
            putJsonObject("actionChip") { put("type", "string") }
            putJsonObject("contextSourcesUsed") {
                put("type", "array")
                putJsonObject("items") { put("type", "string") }
            }
            putJsonObject("updatedReason") { put("type", "string") }
        }
        put("required", buildJsonArray {
            add(JsonPrimitive("headline"))
            add(JsonPrimitive("summary"))
            add(JsonPrimitive("primaryMetric"))
            add(JsonPrimitive("primaryMetricLabel"))
            add(JsonPrimitive("mood"))
            add(JsonPrimitive("items"))
        })
    }

    /**
     * Extracts the last consecutive run of text from trailing `model_output` steps
     * per the Interactions API REST response contract.
     */
    fun extractOutputText(rawResponseJson: String): String? {
        val root = runCatching { json.parseToJsonElement(rawResponseJson).jsonObject }.getOrNull()
            ?: return null
        val steps = root["steps"]?.jsonArray ?: return null
        val chunks = mutableListOf<String>()
        for (i in steps.lastIndex downTo 0) {
            val step = steps[i].jsonObject
            val stepType = step["type"]?.jsonPrimitive?.contentOrNull
            if (stepType == "model_output") {
                val content = step["content"]?.jsonArray.orEmpty()
                val stepTexts = content.mapNotNull { part ->
                    val obj = part.jsonObject
                    if (obj["type"]?.jsonPrimitive?.contentOrNull == "text") {
                        obj["text"]?.jsonPrimitive?.contentOrNull
                    } else null
                }
                if (stepTexts.isNotEmpty()) {
                    chunks.add(0, stepTexts.joinToString(""))
                }
            } else if (chunks.isNotEmpty()) {
                break
            }
        }
        return chunks.joinToString("").takeIf { it.isNotBlank() }
    }

    fun parseWidgetPayload(rawOutputJson: String, modelName: String): WidgetContentPayload {
        val cleaned = rawOutputJson.trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val obj = json.parseToJsonElement(cleaned).jsonObject

        val items = obj["items"]?.jsonArray.orEmpty().take(4).mapNotNull { elem ->
            runCatching {
                val itemObj = elem.jsonObject
                val rawPriority = itemObj["priority"]?.jsonPrimitive?.contentOrNull?.uppercase()
                val priority = runCatching { ItemPriority.valueOf(rawPriority ?: "MEDIUM") }
                    .getOrDefault(ItemPriority.MEDIUM)
                WidgetItem(
                    title = itemObj["title"]?.jsonPrimitive?.contentOrNull.orEmpty().take(48),
                    meta = itemObj["meta"]?.jsonPrimitive?.contentOrNull.orEmpty().take(28),
                    priority = priority,
                    sourceTag = itemObj["sourceTag"]?.jsonPrimitive?.contentOrNull.orEmpty().take(16).ifBlank { "AI" },
                    deepLinkHint = itemObj["deepLinkHint"]?.jsonPrimitive?.contentOrNull.orEmpty()
                )
            }.getOrNull()
        }

        val sourcesUsed = obj["contextSourcesUsed"]?.jsonArray.orEmpty()
            .mapNotNull { it.jsonPrimitive.contentOrNull?.take(16) }
            .distinct()
            .take(5)

        return WidgetContentPayload(
            headline = obj["headline"]?.jsonPrimitive?.contentOrNull.orEmpty().take(44).ifBlank { "Live Context" },
            summary = obj["summary"]?.jsonPrimitive?.contentOrNull.orEmpty().take(150),
            primaryMetric = obj["primaryMetric"]?.jsonPrimitive?.contentOrNull.orEmpty().take(12).ifBlank { "OK" },
            primaryMetricLabel = obj["primaryMetricLabel"]?.jsonPrimitive?.contentOrNull.orEmpty().take(16).uppercase().ifBlank { "STATUS" },
            secondaryMetric = obj["secondaryMetric"]?.jsonPrimitive?.contentOrNull.orEmpty().take(12),
            secondaryMetricLabel = obj["secondaryMetricLabel"]?.jsonPrimitive?.contentOrNull.orEmpty().take(16).uppercase(),
            mood = obj["mood"]?.jsonPrimitive?.contentOrNull.orEmpty().ifBlank { "neutral" },
            items = items,
            actionChip = obj["actionChip"]?.jsonPrimitive?.contentOrNull.orEmpty().take(22),
            contextSourcesUsed = sourcesUsed,
            updatedReason = obj["updatedReason"]?.jsonPrimitive?.contentOrNull.orEmpty().take(80),
            generatedByGemini = true,
            modelName = modelName,
            updatedAtMillis = System.currentTimeMillis()
        )
    }

    companion object {
        const val INTERACTIONS_ENDPOINT = "https://generativelanguage.googleapis.com/v1/interactions"
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    }
}
