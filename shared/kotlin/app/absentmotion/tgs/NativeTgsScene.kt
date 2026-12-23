package app.absentmotion.tgs

import app.absentmotion.tgs.json.JsonArr
import app.absentmotion.tgs.json.JsonBool
import app.absentmotion.tgs.json.JsonObj
import app.absentmotion.tgs.json.deepCopy

/**
 * Editable TGS-native document facade.
 *
 * The JSON tree remains the source of truth so unknown TGS/Lottie fields survive
 * edits and round trips. This type deliberately has no XML or legacy Scene dependency.
 */
class NativeTgsScene private constructor(val document: TgsDocument) {
    val width: Int get() = document.width
    val height: Int get() = document.height
    val frameRate: Double get() = document.frameRate
    val inPoint: Double get() = document.inPoint
    val outPoint: Double get() = document.outPoint
    val durationSeconds: Double get() = document.durationSeconds
    val layers: List<NativeTgsLayer>
        get() = document.layers.items.mapIndexedNotNull { index, value ->
            (value as? JsonObj)?.let { NativeTgsLayer(index, it) }
        }

    fun layerAt(index: Int): NativeTgsLayer? =
        document.layerAt(index)?.let { NativeTgsLayer(index, it) }

    fun renameLayer(index: Int, name: String): NativeTgsScene {
        require(name.isNotBlank()) { "Layer name must not be blank" }
        requireNotNull(document.layerAt(index)) { "Layer index is out of range" }.putString("nm", name)
        return this
    }

    fun setLayerHidden(index: Int, hidden: Boolean): NativeTgsScene {
        requireNotNull(document.layerAt(index)) { "Layer index is out of range" }["hd"] = JsonBool(hidden)
        return this
    }

    fun replaceLayer(index: Int, layer: JsonObj): NativeTgsScene {
        require(index in document.layers.items.indices) { "Layer index is out of range" }
        document.layers.items[index] = layer.deepCopy() as JsonObj
        return this
    }

    fun addLayer(layer: JsonObj, index: Int = document.layers.items.size): NativeTgsScene {
        document.addLayer(layer.deepCopy() as JsonObj, index)
        return this
    }

    fun removeLayer(index: Int): NativeTgsScene {
        require(index in document.layers.items.indices) { "Layer index is out of range" }
        document.removeLayer(index)
        return this
    }

    fun moveLayer(from: Int, to: Int): NativeTgsScene {
        require(from in document.layers.items.indices && to in document.layers.items.indices) {
            "Layer index is out of range"
        }
        if (from != to) document.layers.items.add(to, document.layers.items.removeAt(from))
        return this
    }

    /** Serialize the edited native document directly to compressed TGS. */
    fun toTgs(): ByteArray = TgsCodec.writeTgs(document)

    companion object {
        fun read(bytes: ByteArray): NativeTgsScene = NativeTgsScene(TgsCodec.read(bytes))
        fun parse(json: String): NativeTgsScene = NativeTgsScene(TgsCodec.fromJson(json))
        fun fromDocument(document: TgsDocument): NativeTgsScene =
            NativeTgsScene(TgsDocument(document.root.deepCopy() as JsonObj))
    }
}

data class NativeTgsLayer internal constructor(val index: Int, val data: JsonObj) {
    val name: String get() = data.string("nm").orEmpty()
    val type: Int get() = data.int("ty") ?: -1
    val inPoint: Double get() = data.double("ip") ?: 0.0
    val outPoint: Double get() = data.double("op") ?: 0.0
    val isHidden: Boolean get() = data["hd"] == JsonBool(true)
    val parentIndex: Int? get() = data.int("parent")
    val transform: JsonObj? get() = data.obj("ks")
    val shapes: JsonArr? get() = data.arr("shapes")
    val precompositionLayers: JsonArr? get() = data.arr("layers")
}
