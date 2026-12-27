package com.nebulousprime26.mileage_tracker.feature.changelog

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

@RunWith(RobolectricTestRunner::class)
class ChangelogProviderTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun `tagged notes select the offered version and recognize localized headings`() {
        for ((language, heading, item) in listOf(
            Triple("en", "Fixed", "Trip dates"),
            Triple("nl", "Opgelost", "Ritdatums"),
        )) {
            val markdown = """
                ## [2.0] - 2026-12-24
                ### $heading
                - Other version
                ## [1.1] - 2026-12-01
                ### $heading
                - $item
            """.trimIndent()
            val provider = ChangelogProvider(context, language)
            val notes = assertNotNull(provider.parseVersion(markdown, "1.1"))
            assertEquals("2026-12-01", notes.date)
            val section = notes.sections.single()
            assertEquals(SectionKind.Fixed, section.kind)
            assertEquals(heading, section.displayTitle)
            assertEquals(listOf(item), section.items)
            assertNull(provider.parseVersion(markdown, "3.0"))
        }
    }
}
