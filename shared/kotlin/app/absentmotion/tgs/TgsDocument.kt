package app.absentmotion.tgs

import app.absentmotion.tgs.json.JsonArr
import app.absentmotion.tgs.json.JsonObj
import app.absentmotion.tgs.json.JsonValue

/**
 * Lossless editable Lottie/TGS document wrapper.
 * The JSON tree remains authoritative so unsupported Lottie features are never discarded.
 */
class TgsDocument(val root: JsonObj) {
    init { require(root.arr("layers") != null) { "Not a Lottie animation: missing 'layers' array" } }

    var name: String?
        get() = root.string("nm")
        set(value) { if (value == null) root.remove("nm") else root.putString("nm", value) }
    var frameRate: Double
        get() = root.double("fr") ?: 30.0
        set(value) { root.putDouble("fr", value) }
    var inPoint: Double
        get() = root.double("ip") ?: 0.0
        set(value) { root.putDouble("ip", value) }
    var outPoint: Double
        get() = root.double("op") ?: 0.0
        set(value) { root.putDouble("op", value) }

    val width: Int get() = root.int("w") ?: 0
    val height: Int get() = root.int("h") ?: 0
    val layers: JsonArr get() = root.arr("layers")!!
    val layerCount: Int get() = layers.items.size
    val durationSeconds: Double get() = if (frameRate > 0.0) (outPoint - inPoint) / frameRate else 0.0
    fun layerAt(index: Int): JsonObj? = layers.items.getOrNull(index) as? JsonObj
    fun addLayer(layer: JsonObj, index: Int = layers.items.size) { layers.items.add(index.coerceIn(0, layers.items.size), layer) }
    fun removeLayer(index: Int): JsonValue? = if (index in layers.items.indices) layers.items.removeAt(index) else null
}
