package com.nebulousprime26.mileage_tracker.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp

/**
 * Keeps items on one row only when their preferred widths fit.
 * With unequal widths, the first item receives any remaining horizontal space.
 * Form fields use a font-scaled minimum instead of widths that change while typing.
 */
@Composable
internal fun AdaptiveRow(
    modifier: Modifier = Modifier,
    spacing: Dp = 8.dp,
    minItemWidth: Dp? = null,
    equalWidth: Boolean = true,
    content: @Composable () -> Unit,
) {
    val fontScale = LocalDensity.current.fontScale
    Layout(content = content, modifier = modifier) { measurables, constraints ->
        require(constraints.hasBoundedWidth) { "AdaptiveRow requires a bounded width" }
        val gap = spacing.roundToPx()
        val fieldWidth = minItemWidth?.let { (it * fontScale).roundToPx() }
        val preferredWidths = measurables.map {
            fieldWidth ?: it.maxIntrinsicWidth(Constraints.Infinity)
        }
        val requiredWidth = requiredRowWidth(preferredWidths, gap, equalWidth)
        val horizontal = requiredWidth <= constraints.maxWidth
        val preferredWidth = if (horizontal) {
            requiredWidth.toInt()
        } else {
            constraints.maxWidth
        }
        val width = constraints.constrainWidth(preferredWidth)
        val placeables = measurables.mapIndexed { index, measurable ->
            val itemWidth = when {
                !horizontal -> width
                equalWidth -> (width - gap * (measurables.size - 1)) / measurables.size
                index == 0 -> preferredWidths[index] + (width - preferredWidth)
                else -> preferredWidths[index]
            }
            measurable.measure(Constraints.fixedWidth(itemWidth))
        }
        val height = if (horizontal) {
            placeables.maxOfOrNull { it.height } ?: 0
        } else {
            placeables.sumOf { it.height } + gap * (placeables.size - 1).coerceAtLeast(0)
        }
        layout(width, constraints.constrainHeight(height)) {
            var offset = 0
            placeables.forEach {
                if (horizontal) {
                    it.placeRelative(offset, (height - it.height) / 2)
                    offset += it.width + gap
                } else {
                    it.placeRelative(0, offset)
                    offset += it.height + gap
                }
            }
        }
    }
}

internal fun requiredRowWidth(
    widths: List<Int>,
    spacing: Int,
    equalWidth: Boolean = true,
): Long {
    val contentWidth = if (equalWidth) {
        (widths.maxOrNull() ?: 0).toLong() * widths.size
    } else {
        widths.sumOf { it.toLong() }
    }
    return contentWidth + spacing.toLong() * (widths.size - 1).coerceAtLeast(0)
}
