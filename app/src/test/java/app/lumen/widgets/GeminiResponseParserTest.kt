package app.lumen.widgets

import app.lumen.widgets.ai.GeminiClient
import app.lumen.widgets.data.templates.WidgetTemplates
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GeminiResponseParserTest {

    private val client = GeminiClient()

    @Test
    fun buildsZeroRetentionStructuredRequest() {
        val cfg = WidgetTemplates.defaultWidgets().first()
        val req = client.buildRequestPayload(
            model = "gemini-4-hydrogen",
            widgetConfig = cfg,
            contextJson = "{\"system\":{}}",
            zeroRetention = true
        )
        assertTrue(req.contains("\"store\":false"))
        assertTrue(req.contains("\"mime_type\":\"application/json\""))
        assertTrue(req.contains("\"model\":\"gemini-4-hydrogen\""))
    }

    @Test
    fun extractsTrailingModelOutputFromInteractionsSteps() {
        val responseJson = """
            {
              "id": "v1_test",
              "status": "completed",
              "steps": [
                {"type": "user_input", "content": [{"type": "text", "text": "hello"}]},
                {"type": "thought", "content": [{"type": "thought", "text": "thinking"}]},
                {"type": "model_output", "content": [{"type": "text", "text": "{\"headline\":\"Ship Day\",\"summary\":\"2 PRs ready, 88% battery.\",\"primaryMetric\":\"88%\",\"primaryMetricLabel\":\"BATTERY\",\"mood\":\"focus\",\"items\":[{\"title\":\"Merge #42\",\"meta\":\"Now\",\"priority\":\"HIGH\",\"sourceTag\":\"Notif\"}],\"contextSourcesUsed\":[\"Notif\",\"System\"]}"}]}
              ]
            }
        """.trimIndent()

        val text = client.extractOutputText(responseJson)
        assertNotNull(text)
        val parsed = client.parseWidgetPayload(text!!, "gemini-4-hydrogen")
        assertEquals("Ship Day", parsed.headline)
        assertEquals("88%", parsed.primaryMetric)
        assertEquals(1, parsed.items.size)
        assertTrue(parsed.generatedByGemini)
        assertFalse(parsed.summary.isBlank())
    }
}
