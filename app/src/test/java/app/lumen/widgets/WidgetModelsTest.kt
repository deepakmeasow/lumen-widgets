package app.lumen.widgets

import app.lumen.widgets.data.model.WidgetExportBundle
import app.lumen.widgets.data.templates.WidgetTemplates
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetModelsTest {

    @Test
    fun tenCuratedTemplatesAndValidJsonExportRoundTrip() {
        assertEquals(10, WidgetTemplates.all.size)
        val defaults = WidgetTemplates.defaultWidgets()
        assertTrue(defaults.size >= 4)

        val json = Json { encodeDefaults = true; ignoreUnknownKeys = true }
        val encoded = json.encodeToString(WidgetExportBundle(widgets = defaults))
        val decoded = json.decodeFromString<WidgetExportBundle>(encoded)
        assertEquals(defaults.size, decoded.widgets.size)
        assertEquals(defaults.first().id, decoded.widgets.first().id)
    }
}
