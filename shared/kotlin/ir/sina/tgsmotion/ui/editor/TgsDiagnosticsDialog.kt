package ir.sina.tgsmotion.ui.editor

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import ir.sina.tgsmotion.model.Layer
import ir.sina.tgsmotion.model.Scene
import ir.sina.tgsmotion.model.XmlNode
import ir.sina.tgsmotion.model.content
import ir.sina.tgsmotion.model.font
import ir.sina.tgsmotion.model.textSize
import ir.sina.tgsmotion.model.wrapWidth
import ir.sina.tgsmotion.tgs.TgsCodec

internal data class TgsDiagnosticReport(val json: String, val text: String)

internal object TgsProjectDiagnostics {
    fun create(scene: Scene): TgsDiagnosticReport {
        val layerJson = ArrayList<String>()
        val lines = ArrayList<String>()
        val issues = ArrayList<String>()
        val seenIds = HashSet<String>()
        var layerCount = 0
        var rootLayerCount = 0
        var nestedLayerCount = 0
        var maxDepth = 0
        var rawNodeCount = 0
        var mediaCount = 0
        var textLayers = 0
        var textCodePoints = 0
        var replacementCharacters = 0
        var effectCount = 0
        var keyframeCount = 0
        var maskCandidates = 0
        var excludeCandidates = 0
        var shapeNodes = 0
        var gradientNodes = 0
        var fillNodes = 0
        var strokeNodes = 0
        val nodeInventory = sortedMapOf<String, Int>()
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
            maxDepth = maxOf(maxDepth, depth)
            mediaCount += current.media.size
            for (layer in current.layers) {
                layerCount++
                if (depth == 0) rootLayerCount++ else nestedLayerCount++
                val idKey = "$path:${layer.id}"
                if (layer.id == 0L) issues += "Layer with missing/invalid ID at $path: ${layer.label.ifBlank { layer.kind }}"
                else if (!seenIds.add(idKey)) issues += "Duplicate layer ID ${layer.id} in $path"

                val rawNodes = descendants(layer.node).toList()
                rawNodeCount += rawNodes.size
                rawNodes.forEach { nodeInventory[it.name] = (nodeInventory[it.name] ?: 0) + 1 }
                val gradients = rawNodes.count { it.name.contains("gradient", ignoreCase = true) }
                val fills = rawNodes.count { it.name == "fill" }
                val strokes = rawNodes.count { it.name == "stroke" }
                gradientNodes += gradients
                fillNodes += fills
                strokeNodes += strokes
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

                val pathLabel = path + "/" + layer.label.ifBlank { layer.kind } + "#" + layer.id
                if (layer.startTime < 0 || layer.endTime > current.totalTime) {
                    issues += "Layer " + layer.id + " timing " + layer.startTime + ".." + layer.endTime + " ms exceeds its scene timeline 0.." + current.totalTime + " ms at " + path
                }
                val sampleTimes = listOf(0, current.totalTime / 2, current.totalTime).distinct()
                val samples = sampleTimes.map { timeMs ->
                    val sampled = layer.at(timeMs, current.fps)
                    Triple(timeMs, current.frameAt(timeMs), sampled)
                }
                val keyframeTimesMs = layer.keyframeTimes()
                val outOfRangeKeys = keyframeTimesMs.filter { it < layer.startTime || it > layer.endTime }
                if (outOfRangeKeys.isNotEmpty()) issues += "Layer " + layer.id + " has keyframes outside its layer range: " + outOfRangeKeys.joinToString()
                val sampleJson = samples.joinToString(",") { sample ->
                    val timeMs = sample.first
                    val frame = sample.second
                    val sampled = sample.third
                    "{\"timeMs\":" + timeMs + ",\"frame\":" + frame +
                        ",\"active\":" + sampled.activeAt(timeMs) +
                        ",\"position\":" + vector(sampled.location) +
                        ",\"pivot\":" + vector(sampled.pivot) +
                        ",\"scale\":" + vector(sampled.scale) +
                        ",\"rotationDegrees\":" + number(sampled.rotation) +
                        ",\"opacity\":" + number(sampled.opacity) + "}"
                }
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
                    append("\"keyframeTimesMs\":[").append(keyframeTimesMs.joinToString(",")).append("],")
                    append("\"outOfRangeKeyframeTimesMs\":[").append(outOfRangeKeys.joinToString(",")).append("],")
                    append("\"sampledValues\":[").append(sampleJson).append("],")
                    append("\"gradientNodeCount\":").append(gradients).append(',')
                    append("\"fillNodeCount\":").append(fills).append(',')
                    append("\"strokeNodeCount\":").append(strokes).append(',')
                    append("\"transformRaw\":{")
                    append(rawTransform.entries.joinToString(",") { quote(it.key) + ":" + quote(it.value) })
                    append("},")
                    append("\"rawLayerXml\":").append(quote(layer.node.toXml()))
                    append("}")
                }
                lines += pathLabel + " | kind=" + layer.kind + " | time=" + layer.startTime + ".." + layer.endTime + "ms | pos=" + vector(layer.location) + " | pivot=" + vector(layer.pivot) + " | scale=" + vector(layer.scale) + " | opacity=" + number(opacity) + " | blend=" + rawBlend + " | textChars=" + (if (isText) textContent.codePointCount(0, textContent.length) else 0) + " | effects=" + effects + " | keyframes=" + keyframes + " | keyTimes=" + keyframeTimesMs.joinToString()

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
            append("\"rootLayers\":").append(rootLayerCount).append(',')
            append("\"nestedLayers\":").append(nestedLayerCount).append(',')
            append("\"maxNestingDepth\":").append(maxDepth).append(',')
            append("\"rawXmlNodes\":").append(rawNodeCount).append(',')
            append("\"mediaDeclarations\":").append(mediaCount).append(',')
            append("\"textLayers\":").append(textLayers).append(',')
            append("\"textCodePoints\":").append(textCodePoints).append(',')
            append("\"replacementCharacters\":").append(replacementCharacters).append(',')
            append("\"effects\":").append(effectCount).append(',')
            append("\"keyframes\":").append(keyframeCount).append(',')
            append("\"geometryNodes\":").append(shapeNodes).append(',')
            append("\"gradientNodes\":").append(gradientNodes).append(',')
            append("\"fillNodes\":").append(fillNodes).append(',')
            append("\"strokeNodes\":").append(strokeNodes).append(',')
            append("\"maskCandidates\":").append(maskCandidates).append(',')
            append("\"excludeCandidates\":").append(excludeCandidates).append(',')
            append("\"nestedScenes\":").append(nestedScenes).append(',')
            append("\"opacityOutOfRange\":").append(invalidOpacity)
            append("},\n")
            append("  \"nodeInventory\":{").append(nodeInventory.entries.joinToString(",") { quote(it.key) + ":" + it.value }).append("},\n")
            append("  \"renderInspection\":\"Model values are sampled at scene start, midpoint and end. Pixel-level Canvas output, GPU compositing and glyph rasterization are not measured.\",\n")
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
            appendLine("Layers: " + layerCount + " (root: " + rootLayerCount + ", nested: " + nestedLayerCount + ") | max nesting depth: " + maxDepth)
            appendLine("Raw XML nodes: " + rawNodeCount + " | Media declarations: " + mediaCount)
            appendLine("Text layers: " + textLayers + " | Text code points: " + textCodePoints)
            appendLine("Replacement characters (U+FFFD): $replacementCharacters")
            appendLine("Effects: " + effectCount + " | Keyframes: " + keyframeCount + " | Geometry nodes: " + shapeNodes)
            appendLine("Fill nodes: " + fillNodes + " | Stroke nodes: " + strokeNodes + " | Gradient nodes: " + gradientNodes)
            appendLine("XML node inventory: " + nodeInventory.entries.joinToString { it.key + "=" + it.value })
            appendLine("Mask candidates: $maskCandidates | Exclude candidates: $excludeCandidates | Nested scenes: $nestedScenes")
            appendLine("Opacity values outside 0..1: $invalidOpacity")
            appendLine()
            appendLine("ISSUES / WARNINGS")
            if (issues.isEmpty()) appendLine("No structural warnings detected by the model-level checks.")
            else issues.forEach { appendLine("- $it") }
            appendLine()
            appendLine("LAYER TRANSFORMS AND TIMING")
            lines.forEach { appendLine(it) }
            appendLine()
            appendLine("FRAME SAMPLES")
            appendLine("JSON includes model-evaluated position, pivot, scale, rotation and opacity at scene start, midpoint and end. Nested scenes use their local timeline.")
            appendLine()
            appendLine("LIMITATION")
            appendLine("This report captures the imported project model, per-layer keyframe times, and sampled model values. It does not yet compare against the original TGS source document and does not measure pixel-level renderer output, glyph rasterization, or GPU compositing.")
        }
        return TgsDiagnosticReport(json, text)
    }
}

@Composable
internal fun TgsDiagnosticsDialog(scene: Scene, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val baseReport = remember(scene.node) { TgsProjectDiagnostics.create(scene) }
    val comparisonState = remember(scene.node) { mutableStateOf<TgsDiagnosticReport?>(null) }
    val report = comparisonState.value ?: baseReport
    val sourceLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                val input = context.contentResolver.openInputStream(uri) ?: error("Cannot open selected TGS file")
                input.use { TgsCodec.read(it) }
            }.onSuccess { source ->
                comparisonState.value = TgsSourceComparison.create(scene, source)
                Toast.makeText(context, "Source comparison complete", Toast.LENGTH_SHORT).show()
            }.onFailure { error ->
                Toast.makeText(context, "TGS comparison failed: ${error.message}", Toast.LENGTH_LONG).show()
            }
        }
    }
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
                Text("Read-only diagnostics for the current project. Select the original TGS to compare source layers with the imported project model.")
                Row {
                    TextButton(onClick = { sourceLauncher.launch(arrayOf("application/gzip", "application/json", "application/octet-stream", "*/*")) }) {
                        Text(if (comparisonState.value == null) "Compare original TGS" else "Choose another TGS")
                    }
                    if (comparisonState.value != null) {
                        TextButton(onClick = { comparisonState.value = null }) { Text("Clear comparison") }
                    }
                }
                Text(
                    report.text,
                    Modifier.padding(top = 12.dp).verticalScroll(rememberScrollState()),
                )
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
