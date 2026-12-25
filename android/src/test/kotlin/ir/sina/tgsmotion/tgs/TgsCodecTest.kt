package ir.sina.tgsmotion.tgs

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TgsCodecTest {
    private val sample = """{"v":"5.7.0","fr":60,"ip":0,"op":180,"w":512,"h":512,"nm":"sample","layers":[{"ty":4,"ind":1,"nm":"shape","ks":{},"shapes":[]}],"custom":{"keep":true}}"""

    @Test fun readsPlainLottieJsonAndKeepsUnknownFields() {
        val document = TgsCodec.fromJson(sample)
        assertEquals(512, document.width)
        assertEquals(512, document.height)
        assertEquals(60.0, document.frameRate, 0.0)
        assertEquals(1, document.layerCount)
        assertTrue(document.root.obj("custom")?.has("keep") == true)
    }

    @Test fun gzipRoundTripPreservesDocumentTree() {
        val original = TgsCodec.fromJson(sample)
        val encoded = TgsCodec.writeTgs(original)
        assertTrue(TgsCodec.isGzip(encoded))
        val decoded = TgsCodec.read(encoded)
        assertEquals(original.width, decoded.width)
        assertEquals(original.height, decoded.height)
        assertEquals(original.layerCount, decoded.layerCount)
        assertEquals(TgsCodec.toJson(original), TgsCodec.toJson(decoded))
    }

    @Test fun exposesEditableLayerTreeWithoutDroppingOtherFields() {
        val document = TgsCodec.fromJson(sample)
        val layer = document.layerAt(0)!!
        layer.putString("nm", "renamed")
        document.name = "edited"
        val roundTrip = TgsCodec.fromJson(TgsCodec.toJson(document))
        assertEquals("edited", roundTrip.name)
        assertEquals("renamed", roundTrip.layerAt(0)?.string("nm"))
        assertTrue(roundTrip.root.obj("custom")?.has("keep") == true)
    }

    @Test fun layerOrderingAndRemovalRemainEditable() {
        val document = TgsCodec.fromJson(sample)
        val extra = ir.sina.tgsmotion.tgs.json.JsonObj().apply { putString("nm", "second"); putInt("ty", 4) }
        document.addLayer(extra)
        document.layers.items.add(0, document.layers.items.removeAt(1))
        assertEquals("second", document.layerAt(0)?.string("nm"))
        document.removeLayer(0)
        assertEquals(1, document.layerCount)
    }

    @Test fun rejectsNonLottieJson() {
        val error = runCatching { TgsCodec.fromJson("""{"w":512,"h":512}""") }.exceptionOrNull()
        assertTrue(error is IllegalArgumentException)
    }

    @Test fun rejectsMalformedGzip() {
        val error = runCatching { TgsCodec.read(byteArrayOf(0x1f, 0x8b.toByte(), 0x00)) }.exceptionOrNull()
        assertTrue(error is IllegalArgumentException)
    }
}
