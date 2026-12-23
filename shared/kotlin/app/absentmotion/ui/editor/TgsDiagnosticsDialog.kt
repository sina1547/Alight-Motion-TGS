package app.absentmotion.ui.editor

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import app.absentmotion.model.Layer
import app.absentmotion.model.Scene
import app.absentmotion.model.XmlNode
import app.absentmotion.model.content
import app.absentmotion.model.font
import app.absentmotion.model.textSize
import app.absentmotion.model.wrapWidth

internal data class TgsDiagnosticReport(val json: String, val text: String)

internal object TgsProjectDiagnostics {
    fun create(scene: Scene): TgsDiagnosticReport {
        val layerJson = ArrayList<String>()
        val lines = ArrayList<String>()
        val issues = ArrayList<String>()
        val seenIds = HashSet<String>()
        var layerCount = 0
        var textLayers = 0
        var textCodePoints = 0
        var replacementCharacters = 0
        var effectCount = 0
        var keyframeCount = 0
        var maskCandidates = 0
        var excludeCandidates = 0
        var shapeNodes = 0
        var nestedScenes = 0
        var invalidOpacity = 0

        fun descendants(root: XmlNode): Sequence<XmlNode> = sequence {
            yield(root)
            for (child in root.children) yieldAll(descendants(child))
        }

        fun quote(value: String): String = buildString {
            append('"')
            for (char in value) {
                when (char) {
                    '"' -> append("\\\"")
                    '\\' -> append("\\\\")
                    '\n' -> append("\\n")
                    '\r' -> append("\\r")
                    '\t' -> append("\\t")
                    else -> if (char.code < 0x20) append("\\u%04x".format(char.code)) else append(char)
                }
            }
            append('"')
        }

        fun number(value: Float): String = if (value.isFinite()) value.toString() else "null"
        fun vector(values: FloatArray): String = values.joinToString(prefix = "[", postfix = "]") { number(it) }

        fun walk(current: Scene, path: String, depth: Int) {
            for (layer in current.layers) {
                layerCount++
                val idKey = "$path:${layer.id}"
                if (layer.id == 0L) issues += "Layer with missing/invalid ID at $path: ${layer.label.ifBlank { layer.kind }}"
                else if (!seenIds.add(idKey)) issues += "Duplicate layer ID ${layer.id} in $path"

                val rawNodes = descendants(layer.node).toList()
                val effects = rawNodes.count { it.name == "effect" }
                val keyframes = rawNodes.count { it.name == "kf" }
                val paths = rawNodes.count { it.name in setOf("path", "shape", "rect", "ellipse", "fill", "stroke", "gradient", "trim", "merge") }
                effectCount += effects
                keyframeCount += keyframes
                shapeNodes += paths

                val label = layer.label
                val isText = layer.kind == "text"
                val textContent = if (isText) layer.content else ""
                if (isText) {
                    textLayers++
                    val count = textContent.codePointCount(0, textContent.length)
                    textCodePoints += count
                    val replacements = textContent.count { it == '\uFFFD' }
                    replacementCharacters += replacements
                    if (replacements > 0) issues += "Text layer ${layer.id} contains $replacements replacement character(s) (U+FFFD)"
                    if (textContent.isBlank()) issues += "Text layer ${layer.id} has empty content"
                }

                val rawBlend = layer.node.attrs.filterKeys {
                    it in setOf("blending", "blendMode", "blend", "mask", "matte", "matteMode", "exclude", "clippingMask")
                }.toSortedMap()
                val blendText = rawBlend.values.joinToString(" ").lowercase()
                val isMask = rawBlend.keys.any { it in setOf("mask", "matte", "matteMode", "clippingMask") } ||
                    blendText.contains("mask") || blendText.contains("matte")
                val isExclude = rawBlend.keys.any { it == "exclude" } || blendText.contains("exclude")
                if (isMask) maskCandidates++
                if (isExclude) excludeCandidates++

                val opacity = layer.opacity
                if (!opacity.isFinite() || opacity < 0f || opacity > 1f) {
                    invalidOpacity++
                    issues += "Layer ${layer.id} has opacity outside 0..1: ${number(opacity)}"
                }

                val pathLabel = "$path/${layer.label.ifBlank { layer.kind }}#${layer.id}"
                val transform = layer.node.child("transform")
                val rawTransform = transform?.children.orEmpty().associate { it.name to (it["value"] ?: it.toXml()) }.toSortedMap()
                layerJson += buildString {
                    append("{")
                    append("\"id\":").append(layer.id).append(',')
                    append("\"kind\":").append(quote(layer.kind)).append(',')
                    append("\"label\":").append(quote(layer.label)).append(',')
                    append("\"path\":").append(quote(pathLabel)).append(',')
                    append("\"startTimeMs\":").append(layer.startTime).append(',')
                    append("\"endTimeMs\":").append(layer.endTime).append(',')
                    append("\"hidden\":").append(layer.hidden).append(',')
                    append("\"fillType\":").append(quote(layer.fillType)).append(',')
                    append("\"opacity\":").append(number(opacity)).append(',')
                    append("\"position\":").append(vector(layer.location)).append(',')
                    append("\"pivot\":").append(vector(layer.pivot)).append(',')
                    append("\"scale\":").append(vector(layer.scale)).append(',')
                    append("\"rotationDegrees\":").append(number(layer.rotation)).append(',')
                    append("\"blendMaskAttributes\":{")
                    append(rawBlend.entries.joinToString(",") { quote(it.key) + ":" + quote(it.value) })
                    append("},")
                    append("\"text\":").append(quote(textContent)).append(',')
                    append("\"textCodePoints\":").append(if (isText) textContent.codePointCount(0, textContent.length) else 0).append(',')
                    append("\"effectCount\":").append(effects).append(',')
                    append("\"keyframeCount\":").append(keyframes).append(',')
                    append("\"geometryNodeCount\":").append(paths).append(',')
                    append("\"transformRaw\":{")
                    append(rawTransform.entries.joinToString(",") { quote(it.key) + ":" + quote(it.value) })
                    append("},")
                    append("\"rawLayerXml\":").append(quote(layer.node.toXml()))
                    append("}")
                }
                lines += "$pathLabel | kind=${layer.kind} | pos=${vector(layer.location)} | pivot=${vector(layer.pivot)} | scale=${vector(layer.scale)} | opacity=${number(opacity)} | blend=$rawBlend | textChars=${if (isText) textContent.codePointCount(0, textContent.length) else 0} | effects=$effects | keyframes=$keyframes"

                layer.nested?.let { nested ->
                    nestedScenes++
                    walk(nested, "$pathLabel/scene", depth + 1)
                }
            }
        }

        walk(scene, scene.title.ifBlank { "project" }, 0)
        if (layerCount == 0) issues += "Project contains no layers"
        if (maskCandidates > 0) issues += "Mask/matte-related attributes found: $maskCandidates layer(s); raw values are included, but visual compositing is not evaluated"
        if (excludeCandidates > 0) issues += "Exclude-related attributes found: $excludeCandidates layer(s); raw values are included, but visual compositing is not evaluated"

        val json = buildString {
            append("{\n")
            append("  \"reportVersion\":1,\n")
            append("  \"reportType\":\"TGS Motion project model diagnostics\",\n")
            append("  \"project\":{")
            append("\"title\":").append(quote(scene.title)).append(',')
            append("\"width\":").append(scene.width).append(',')
            append("\"height\":").append(scene.height).append(',')
            append("\"fps\":").append(scene.fps).append(',')
            append("\"totalTimeMs\":").append(scene.totalTime).append(',')
            append("\"lastFrame\":").append(scene.lastFrame).append(',')
            append("\"depthOrder\":").append(scene.depthOrder)
            append("},\n")
            append("  \"summary\":{")
            append("\"layers\":").append(layerCount).append(',')
            append("\"textLayers\":").append(textLayers).append(',')
            append("\"textCodePoints\":").append(textCodePoints).append(',')
            append("\"replacementCharacters\":").append(replacementCharacters).append(',')
            append("\"effects\":").append(effectCount).append(',')
            append("\"keyframes\":").append(keyframeCount).append(',')
            append("\"geometryNodes\":").append(shapeNodes).append(',')
            append("\"maskCandidates\":").append(maskCandidates).append(',')
            append("\"excludeCandidates\":").append(excludeCandidates).append(',')
            append("\"nestedScenes\":").append(nestedScenes).append(',')
            append("\"opacityOutOfRange\":").append(invalidOpacity)
            append("},\n")
            append("  \"renderInspection\":\"Not sampled: this report inspects the live project model and raw layer XML; it does not claim pixel-level Canvas validation.\",\n")
            append("  \"issues\":[").append(issues.joinToString(",") { quote(it) }).append("],\n")
            append("  \"layers\":[\n")
            append(layerJson.joinToString(",\n") { "    $it" })
            append("\n  ]\n}")
        }

        val text = buildString {
            appendLine("TGS MOTION — PROJECT DIAGNOSTICS")
            appendLine("Project: ${scene.title}")
            appendLine("Canvas: ${scene.width} × ${scene.height}")
            appendLine("FPS: ${scene.fps} | Duration: ${scene.totalTime} ms | Last frame: ${scene.lastFrame}")
            appendLine()
            appendLine("SUMMARY")
            appendLine("Layers: $layerCount | Text layers: $textLayers | Text code points: $textCodePoints")
            appendLine("Replacement characters (U+FFFD): $replacementCharacters")
            appendLine("Effects: $effectCount | Keyframes: $keyframeCount | Geometry nodes: $shapeNodes")
            appendLine("Mask candidates: $maskCandidates | Exclude candidates: $excludeCandidates | Nested scenes: $nestedScenes")
            appendLine("Opacity values outside 0..1: $invalidOpacity")
            appendLine()
            appendLine("ISSUES / WARNINGS")
            if (issues.isEmpty()) appendLine("No structural warnings detected by the model-level checks.")
            else issues.forEach { appendLine("- $it") }
            appendLine()
            appendLine("LAYER TRANSFORMS")
            lines.forEach { appendLine(it) }
            appendLine()
            appendLine("LIMITATION")
            appendLine("This report captures the current imported project model and raw layer XML. Pixel-level renderer output, actual glyph rasterization, and GPU compositing are not measured.")
        }
        return TgsDiagnosticReport(json, text)
    }
}

@Composable
internal fun TgsDiagnosticsDialog(scene: Scene, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val report = remember(scene.node) { TgsProjectDiagnostics.create(scene) }
    val jsonLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            runCatching {
                val stream = context.contentResolver.openOutputStream(uri) ?: error("Cannot open destination")
                stream.bufferedWriter(Charsets.UTF_8).use { it.write(report.json) }
            }.onSuccess {
                Toast.makeText(context, "JSON report saved", Toast.LENGTH_SHORT).show()
            }.onFailure {
                Toast.makeText(context, "Could not save report: ${it.message}", Toast.LENGTH_LONG).show()
            }
        }
    }
    val textLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        if (uri != null) {
            runCatching {
                val stream = context.contentResolver.openOutputStream(uri) ?: error("Cannot open destination")
                stream.bufferedWriter(Charsets.UTF_8).use { it.write(report.text) }
            }.onSuccess {
                Toast.makeText(context, "Text report saved", Toast.LENGTH_SHORT).show()
            }.onFailure {
                Toast.makeText(context, "Could not save report: ${it.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("TGS Project Inspector") },
        text = {
            Column(Modifier.fillMaxWidth().heightIn(max = 440.dp)) {
                Text("Read-only diagnostics for the current project. Copy or export the report to share it for debugging.")
                SelectionContainer {
                    Text(
                        report.text,
                        Modifier.padding(top = 12.dp).verticalScroll(rememberScrollState()),
                    )
                }
            }
        },
        confirmButton = {
            Row {
                TextButton(onClick = { clipboard.setText(AnnotatedString(report.text)) }) { Text("Copy report") }
                TextButton(onClick = { clipboard.setText(AnnotatedString(report.json)) }) { Text("Copy JSON") }
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = { textLauncher.launch("tgs-project-diagnostics.txt") }) { Text("Export TXT") }
                TextButton(onClick = { jsonLauncher.launch("tgs-project-diagnostics.json") }) { Text("Export JSON") }
                TextButton(onClick = onDismiss) { Text("Close") }
            }
        },
    )
}
