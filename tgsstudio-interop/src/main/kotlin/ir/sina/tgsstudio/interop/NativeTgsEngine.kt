package ir.sina.tgsstudio.interop

import ir.sina.tgsstudio.document.LottieDocument
import ir.sina.tgsstudio.document.LayerRef
import ir.sina.tgsstudio.document.json.JsonObj
import ir.sina.tgsstudio.editor.EditorSession
import ir.sina.tgsstudio.editor.LayerTarget
import ir.sina.tgsstudio.editor.LayerTiming
import ir.sina.tgsstudio.export.Exporter
import ir.sina.tgsstudio.export.Issue
import ir.sina.tgsstudio.export.Validator
import ir.sina.tgsstudio.parser.TgsCodec
import ir.sina.tgsstudio.renderer.Scene
import ir.sina.tgsstudio.renderer.SceneBuilder

object NativeTgsEngine {
    const val MAX_TGS_BYTES = 128 * 1024 * 1024

    fun open(bytes: ByteArray): NativeTgsSession {
        require(bytes.isNotEmpty() && bytes.size <= MAX_TGS_BYTES) {
            "TGS file must be between 1 byte and 128 MB."
        }
        return NativeTgsSession(EditorSession(TgsCodec.read(bytes)))
    }

    fun parseJson(json: String): NativeTgsSession =
        NativeTgsSession(EditorSession(TgsCodec.fromJson(json)))

    fun fromDocument(document: LottieDocument): NativeTgsSession =
        NativeTgsSession(EditorSession(document))
}

class NativeTgsSession internal constructor(
    val editor: EditorSession,
) {
    val document: LottieDocument get() = editor.doc
    val width: Int get() = document.width
    val height: Int get() = document.height
    val frameRate: Double get() = document.frameRate
    val inPoint: Double get() = document.inPoint
    val outPoint: Double get() = document.outPoint
    val durationFrames: Double get() = document.durationFrames
    val durationSeconds: Double get() = document.durationSeconds
    val layerCount: Int get() = document.layers.size
    val layerNames: List<String> get() = document.layers.map { it.name }

    fun setFrame(frame: Double): Double {
        require(frame.isFinite()) { "Frame must be finite." }
        editor.frame = frame.coerceIn(document.inPoint, document.outPoint)
        return editor.frame
    }

    fun sceneAt(frame: Double): Scene {
        require(frame.isFinite()) { "Frame must be finite." }
        return SceneBuilder(document).build(frame)
    }

    /** Render a vector preview directly from the native TGS document without project-XML conversion. */
    fun renderSvgAt(frame: Double): String {
        require(frame.isFinite()) { "Frame must be finite." }
        return Exporter.svgFrame(document, frame.coerceIn(document.inPoint, document.outPoint))
    }

    fun renameLayer(index: Int, name: String) {
        requireLayer(index)
        editor.rename(LayerTarget(LayerRef(null, index)), name)
    }

    fun setLayerVisible(index: Int, visible: Boolean) {
        requireLayer(index)
        editor.setHidden(LayerTarget(LayerRef(null, index)), !visible)
    }

    fun setLayerOpacity(index: Int, percent: Double) {
        requireLayer(index)
        require(percent.isFinite()) { "Opacity must be finite." }
        editor.setOpacity(LayerTarget(LayerRef(null, index)), percent.coerceIn(0.0, 100.0))
    }

    fun setLayerPosition(index: Int, x: Double, y: Double) {
        requireLayer(index)
        require(x.isFinite() && y.isFinite()) { "Position must be finite." }
        editor.setPosition(LayerTarget(LayerRef(null, index)), x, y)
    }

    fun setLayerScale(index: Int, xPercent: Double, yPercent: Double) {
        requireLayer(index)
        require(xPercent.isFinite() && yPercent.isFinite()) { "Scale must be finite." }
        editor.setScale(LayerTarget(LayerRef(null, index)), xPercent, yPercent)
    }

    fun setLayerRotation(index: Int, degrees: Double) {
        requireLayer(index)
        require(degrees.isFinite()) { "Rotation must be finite." }
        editor.setRotation(LayerTarget(LayerRef(null, index)), degrees)
    }

    fun setLayerAnchor(index: Int, x: Double, y: Double) {
        requireLayer(index)
        require(x.isFinite() && y.isFinite()) { "Anchor must be finite." }
        editor.setAnchor(LayerTarget(LayerRef(null, index)), x, y)
    }

    fun setLayerTiming(index: Int, inPoint: Double, outPoint: Double, startTime: Double, stretch: Double) {
        requireLayer(index)
        require(inPoint.isFinite() && outPoint.isFinite() && startTime.isFinite() && stretch.isFinite()) {
            "Layer timing values must be finite."
        }
        editor.setLayerTiming(LayerRef(null, index), LayerTiming(inPoint, outPoint, startTime, stretch))
    }

    fun validate(): List<Issue> = Validator.validate(document)

    fun exportTgs(): ByteArray = Exporter.tgs(document)

    fun exportJson(): String = TgsCodec.toJson(document)

    private fun requireLayer(index: Int) {
        require(index in document.layers.indices) { "Layer index $index is out of range." }
    }
}
