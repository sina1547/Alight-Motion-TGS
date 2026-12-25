package ir.sina.tgsmotion.ui.editor.panels

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import ir.sina.tgsmotion.R
import ir.sina.tgsmotion.editor.EditorState
import ir.sina.tgsmotion.model.GradientStyle
import ir.sina.tgsmotion.model.GradientStop
import ir.sina.tgsmotion.model.Layer
import ir.sina.tgsmotion.model.gradient
import ir.sina.tgsmotion.model.withGradient
import ir.sina.tgsmotion.ui.HoldName
import ir.sina.tgsmotion.ui.theme.Am

private val Types = listOf("linear", "radial", "sweep")
private val TypeNames = listOf(R.string.gradient_type_linear, R.string.gradient_type_radial, R.string.gradient_type_sweep)
private val TypeActive get() = Am.PanelInset
private val TypeIdle get() = Am.Field
private val Dark get() = Am.FieldHi

@Composable
internal fun GradientPanel(state: EditorState, layer: Layer, modifier: Modifier) {
    val g = layer.gradient
    val stops = g.stops.sortedBy { it.position }
    var editing by remember { mutableIntStateOf(-1) }
    var selectedStop by remember { mutableIntStateOf(0) }
    fun change(next: GradientStyle, key: Any? = null) = state.editSelected(key) { it.withGradient(next) }
    fun withStops(next: List<GradientStop>, key: Any? = null) {
        val sorted = next.sortedBy { it.position }
        if (sorted.size < 2) return
        change(g.copy(startColor = sorted.first().color, endColor = sorted.last().color, stops = sorted), key)
    }
    fun addStop() {
        if (stops.size >= 9) return
        val gap = stops.zipWithNext().maxByOrNull { (a, b) -> b.position - a.position } ?: return
        val position = (gap.first.position + gap.second.position) / 2f
        val color = averageColor(gap.first.color, gap.second.color)
        val next = (stops + GradientStop(position, color)).sortedBy { it.position }
        selectedStop = next.indexOfFirst { it.position == position }
        withStops(next)
        editing = selectedStop
    }
    fun removeStop() {
        if (stops.size <= 2 || selectedStop !in stops.indices) return
        val next = stops.filterIndexed { index, _ -> index != selectedStop }
        selectedStop = selectedStop.coerceAtMost(next.lastIndex)
        withStops(next)
        editing = -1
    }
    Box(modifier) {
        Row(Modifier.offset(198.px, 205.px).size(513.px, 77.px).clip(PanelShape), Arrangement.spacedBy(3.px)) {
            Types.forEachIndexed { i, t ->
                val name = stringResource(TypeNames[i])
                Box(
                    Modifier.weight(1f).fillMaxHeight().background(if (t == g.type) TypeActive else TypeIdle).buttonLabel(name).clickable { change(g.copy(type = t)) },
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(Modifier.size(63.px, 47.px)) { typePicture(t) }
                    HoldName(name)
                }
            }
        }
        Canvas(Modifier.offset(97.px, 384.px).size(718.px, 34.px)) {
            val colorStops = stops.map { it.position.coerceIn(0f, 1f) to Color(it.color) }.toTypedArray()
            drawRect(Brush.horizontalGradient(colorStops = colorStops))
        }
        Row(Modifier.offset(97.px, 425.px).size(680.px, 58.px), Arrangement.spacedBy(8.px), Alignment.CenterVertically) {
            stops.forEachIndexed { index, stop ->
                ColourSwatch(stop.color, 48.px, Modifier, onClick = {
                    selectedStop = index
                    editing = index
                })
            }
        }
        Canvas(Modifier.offset(795.px, 430.px).size(42.px).clickable { addStop() }) {
            val center = Offset(size.width / 2, size.height / 2)
            val half = 7.px.toPx()
            val stroke = 2.px.toPx()
            drawLine(Am.OnDark, Offset(center.x - half, center.y), Offset(center.x + half, center.y), stroke)
            drawLine(Am.OnDark, Offset(center.x, center.y - half), Offset(center.x, center.y + half), stroke)
        }
        Canvas(Modifier.offset(850.px, 430.px).size(42.px).clickable { removeStop() }) {
            val center = Offset(size.width / 2, size.height / 2)
            val half = 7.px.toPx()
            drawLine(Am.OnDark, Offset(center.x - half, center.y), Offset(center.x + half, center.y), 2.px.toPx())
        }
        if (editing >= 0) {
            Box(Modifier.fillMaxSize().clickable(remember { MutableInteractionSource() }, null) { editing = -1 })
            key(editing) {
                val color = stops.getOrNull(editing)?.color ?: g.startColor
                ColorPicker(state, layer, Modifier.offset(28.px, 0.px).size(856.px, 359.px), color) { nextColor, key ->
                    val updated = stops.mapIndexed { index, stop ->
                        if (index == editing) stop.copy(color = nextColor) else stop
                    }
                    withStops(updated, key)
                }
            }
        }
    }
}

private fun averageColor(a: Int, b: Int): Int {
    fun channel(shift: Int) = (((a ushr shift) and 0xff) + ((b ushr shift) and 0xff)) / 2
    return (channel(24) shl 24) or (channel(16) shl 16) or (channel(8) shl 8) or channel(0)
}

private fun DrawScope.typePicture(type: String) {
    val u = 1.px.toPx()
    val corner = CornerRadius(6 * u)
    val half = u
    val inner = Size(size.width - 2 * half, size.height - 2 * half)
    val at = Offset(half, half)
    when (type) {
        "linear" -> drawRoundRect(Brush.verticalGradient(listOf(Am.OnDark, Am.Chosen)), at, inner, corner)
        "radial" -> {
            drawRoundRect(Am.OnDark, at, inner, corner)
            drawCircle(Brush.radialGradient(listOf(Dark, Am.OnDark), center, 21 * u), 21 * u, center)
        }
        else -> drawRoundRect(Brush.sweepGradient(listOf(Dark, Am.OnDark), center), at, inner, corner)
    }
    if (type != "radial") drawRoundRect(Am.OnDark, at, inner, corner, style = Stroke(2 * u))
}
