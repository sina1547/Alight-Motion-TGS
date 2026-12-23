package app.absentmotion.ui.editor

import app.absentmotion.model.Layer
import app.absentmotion.model.Scene
import app.absentmotion.tgs.TgsDocument
import app.absentmotion.tgs.json.JsonArr
import app.absentmotion.tgs.json.JsonNum
import app.absentmotion.tgs.json.JsonObj
import app.absentmotion.tgs.json.JsonValue
import kotlin.math.abs

/**
 * Compares source Lottie/TGS layer metadata with the imported native scene model.
 * This is a structural/model comparison; it does not claim pixel-render equivalence.
 */
internal object TgsSourceComparison {
    private data class SourceLayer(
        val index: Int,
        val id: Long?,
        val name: String,
        val type: Int?,
        val startMs: Double?,
        val endMs: Double?,
        val position: List<Double>?,
        val pivot: List<Double>?,
        val scale: List<Double>?,
        val rotation: Double?,
        val opacity: Double?,
    )

    private data class Difference(val field: String, val source: String, val imported: String, val detail: String)

    fun create(scene: Scene, source: TgsDocument): TgsDiagnosticReport {
        val fps = source.frameRate.takeIf { it.isFinite() && it > 0.0 } ?: 30.0
        val sourceLayers = source.layers.items.mapIndexedNotNull { index, value ->
            val obj = value as? JsonObj ?: return@mapIndexedNotNull null
            fun property(name: String): JsonValue? = obj.obj("ks")?.obj(name)?.get("k")
                ?: obj.obj("ks")?.get(name)?.let { it as? JsonValue }
            fun firstNumbers(value: JsonValue?): List<Double>? {
                val resolved = when (value) {
                    is JsonArr -> {
                        val first = value.items.firstOrNull()
                        if (first is JsonObj) first["s"] ?: first["e"] else value
                    }
                    else -> value
                }
                val array = resolved as? JsonArr ?: return (resolved as? JsonNum)?.let { listOf(it.value.toDouble()) }
                val numbers = array.items.mapNotNull { (it as? JsonNum)?.value?.toDouble() }
                return numbers.takeIf { it.isNotEmpty() }
            }
            fun scalar(name: String): Double? = firstNumbers(property(name))?.firstOrNull()
            val layerName = obj.string("nm")?.takeIf { it.isNotBlank() } ?: "Layer ${index + 1}"
            SourceLayer(
                index = index,
                id = obj.int("ind")?.toLong(),
                name = layerName,
                type = obj.int("ty"),
                startMs = obj.double("ip")?.times(1000.0 / fps),
                endMs = obj.double("op")?.times(1000.0 / fps),
                position = firstNumbers(property("p")),
                pivot = firstNumbers(property("a")),
                scale = firstNumbers(property("s"))?.map { it / 100.0 },
                rotation = scalar("r"),
                opacity = scalar("o")?.div(100.0),
            )
        }

        val imported = flatten(scene)
        val used = HashSet<Int>()
        val blocks = ArrayList<String>()
        val warnings = ArrayList<String>()
        var matched = 0
        var missing = 0

        sourceLayers.forEach { original ->
            val byId = original.id?.let { id -> imported.indices.firstOrNull { it !in used && imported[it].id == id && id != 0L } } ?: -1
            val byName = if (byId < 0) imported.indices.firstOrNull { it !in used && imported[it].label.equals(original.name, true) } ?: -1 else -1
            val candidateIndex = when {
                byId >= 0 -> byId
                byName >= 0 -> byName
                original.index in imported.indices && original.index !in used -> original.index
                else -> -1
            }
            if (candidateIndex < 0) {
                missing++
                warnings += "Source layer '${original.name}' (index ${original.index}, ind=${original.id ?: "n/a"}) has no matching imported layer."
                blocks += "- MISSING: ${original.name} [source index ${original.index}]"
                return@forEach
            }
            used += candidateIndex
            matched++
            val layer = imported[candidateIndex]
            val matchMethod = if (byId >= 0) "layer ID" else if (byName >= 0) "name" else "index fallback"
            val differences = compare(original, layer, fps)
            blocks += buildString {
                append("- ${original.name} -> ${layer.label.ifBlank { layer.kind }}#${layer.id} (matched by ${matchMethod})")
                if (differences.isEmpty()) append("\n  No checked model-field differences beyond tolerance.")
                else differences.forEach { d ->
                    append("\n  * ${d.field}: source=${d.source}, imported=${d.imported} — ${d.detail}")
                }
            }
            differences.forEach { d ->
                if (d.field == "Position" || d.field == "Pivot" || d.field == "Scale" || d.field == "Rotation" || d.field == "Opacity" || d.field.startsWith("Timing")) {
                    warnings += "${original.name}: ${d.field} differs (${d.source} vs ${d.imported})."
                }
            }
        }

        val extras = imported.indices.filter { it !in used }.map { imported[it] }
        extras.forEach { warnings += "Imported-only layer '${it.label.ifBlank { it.kind }}'#${it.id} has no matched source layer." }
        val summary = "Source layers=${sourceLayers.size}, imported layers=${imported.size}, matched=${matched}, missing source matches=${missing}, imported-only=${extras.size}."
        val comparisonJson = buildString {
            append("{")
            append("\"source\":{\"name\":${q(source.name.orEmpty())},\"width\":${source.width},\"height\":${source.height},\"fps\":${fps},\"inPoint\":${source.inPoint},\"outPoint\":${source.outPoint}},")
            append("\"summary\":${q(summary)},")
            append("\"matched\":${matched},\"missing\":${missing},\"importedOnly\":${extras.size},")
            append("\"warnings\":[")
            append(warnings.joinToString(",") { q(it) })
            append("],\"details\":[")
            append(blocks.joinToString(",") { q(it) })
            append("]}")
        }
        val base = TgsProjectDiagnostics.create(scene)
        val json = base.json.removeSuffix("\n}") + ",\n  \"sourceComparison\":" + comparisonJson + "\n}"
        val text = base.text + "\n\nSOURCE TGS ↔ IMPORTED PROJECT COMPARISON\n" +
            "Source: ${source.name ?: "unnamed"} | Canvas: ${source.width} × ${source.height} | FPS: ${fps} | Frames: ${source.inPoint}..${source.outPoint}\n" +
            summary + "\n" +
            (if (warnings.isEmpty()) "No unmatched layers or out-of-tolerance model differences detected.\n" else warnings.joinToString("\n") { "- " + it } + "\n") +
            "\nMATCH DETAILS\n" + blocks.joinToString("\n") + "\n\n" +
            "COMPARISON LIMITS\n" +
            "Source transform values use Lottie units (scale converted from percent and opacity from percent). Matching prefers source ind ↔ imported layer ID, then name, then index fallback. Only static values or the first keyframe value are compared; animated curves, parent-composed world matrices, shape geometry, effects, media pixels and final Canvas/GPU output are not verified."
        return TgsDiagnosticReport(json, text)
    }

    private fun compare(source: SourceLayer, imported: Layer, fps: Double): List<Difference> {
        val out = ArrayList<Difference>()
        fun vector(field: String, expected: List<Double>?, actual: FloatArray?, tolerance: Double = 1.0) {
            if (expected == null || actual == null) return
            val count = minOf(expected.size, actual.size, 2)
            if (count == 0) return
            val a = expected.take(count)
            val b = actual.take(count).map { it.toDouble() }
            if (a.indices.any { abs(a[it] - b[it]) > tolerance }) {
                out += Difference(field, a.joinToString(prefix = "[", postfix = "]"), b.joinToString(prefix = "[", postfix = "]"), "component delta exceeds ${tolerance}")
            }
        }
        vector("Position", source.position, imported.location)
        vector("Pivot", source.pivot, imported.pivot)
        vector("Scale", source.scale, imported.scale, 0.02)
        source.rotation?.let { expected ->
            val actual = imported.rotation.toDouble()
            if (abs(expected - actual) > 1.0) out += Difference("Rotation", expected.toString(), actual.toString(), "angle delta exceeds 1 degree")
        }
        source.opacity?.let { expected ->
            val actual = imported.opacity.toDouble()
            if (abs(expected - actual) > 0.02) out += Difference("Opacity", expected.toString(), actual.toString(), "opacity delta exceeds 0.02")
        }
        val frameToleranceMs = 1000.0 / fps + 1.0
        source.startMs?.let { expected ->
            if (abs(expected - imported.startTime) > frameToleranceMs) out += Difference("Timing start", expected.toString(), imported.startTime.toString(), "difference exceeds one source frame")
        }
        source.endMs?.let { expected ->
            if (abs(expected - imported.endTime) > frameToleranceMs) out += Difference("Timing end", expected.toString(), imported.endTime.toString(), "difference exceeds one source frame")
        }
        return out
    }

    private fun flatten(root: Scene): List<Layer> = buildList {
        fun walk(scene: Scene) {
            scene.layers.forEach { layer ->
                add(layer)
                layer.nested?.let(::walk)
            }
        }
        walk(root)
    }

    private fun q(value: String): String = buildString {
        append('"')
        value.forEach { c ->
            when (c) {
                '"' -> append("\\\"")
                '\\' -> append("\\\\")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> if (c.code < 0x20) append("\\u%04x".format(c.code)) else append(c)
            }
        }
        append('"')
    }
}
