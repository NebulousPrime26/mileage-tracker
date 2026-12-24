package com.nebulousprime26.mileage_tracker.core.ui

import org.junit.jupiter.api.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AdaptiveRowTest {
    @Test
    fun `equal-width buttons must all accommodate the longest label`() {
        val requiredWidth = requiredRowWidth(listOf(80, 100, 50), spacing = 8)
        assertFalse(requiredWidth <= 280)
        assertTrue(requiredWidth <= 316)
    }

    @Test
    fun `spacing is included at the exact fit boundary`() {
        val requiredWidth = requiredRowWidth(listOf(96, 96, 96), spacing = 8)
        assertTrue(requiredWidth <= 304)
        assertFalse(requiredWidth <= 303)
    }

    @Test
    fun `larger measured text stacks without relying on a device breakpoint`() {
        assertTrue(requiredRowWidth(listOf(80, 80), spacing = 8) <= 240)
        assertFalse(requiredRowWidth(listOf(130, 130), spacing = 8) <= 240)
    }

    @Test
    fun `very wide intrinsic content cannot overflow into a false fit`() {
        assertFalse(requiredRowWidth(listOf(Int.MAX_VALUE, Int.MAX_VALUE), 8) <= 320)
    }

    @Test
    fun `title and action fit without forcing equal column widths`() {
        val widths = listOf(240, 80)
        assertTrue(requiredRowWidth(widths, spacing = 8, equalWidth = false) <= 328)
        assertFalse(requiredRowWidth(widths, spacing = 8, equalWidth = false) <= 327)
        assertFalse(requiredRowWidth(widths, spacing = 8) <= 328)
    }
}
