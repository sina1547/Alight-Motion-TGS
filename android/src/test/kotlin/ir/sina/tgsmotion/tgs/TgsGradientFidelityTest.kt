package ir.sina.tgsmotion.tgs

import ir.sina.tgsstudio.TgsMotionInterop
import ir.sina.tgsstudio.document.json.JsonArr
import ir.sina.tgsstudio.document.json.JsonNum
import ir.sina.tgsstudio.document.json.JsonObj
import ir.sina.tgsstudio.parser.TgsCodec
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TgsGradientFidelityTest {
    private fun fixed(value: String) = """{"a":0,"k":$value}"""

    private fun sticker(paint: String, layerExtra: String = ""): ByteArray {
        val transform = """{"p":${fixed("[256,256,0]")},"a":${fixed("[0,0,0]")},"s":${fixed("[100,100,100]")},"r":${fixed("0")},"o":${fixed("100")}}"""
        val rect = """{"ty":"rc","p":${fixed("[10,20]")},"s":${fixed("[100,60]")},"r":${fixed("0")}}"""
        val group = """{"ty":"tr","p":${fixed("[0,0]")},"a":${fixed("[0,0]")},"s":${fixed("[100,100]")},"r":${fixed("0")},"o":${fixed("100")}}"""
        val layer = """{"ty":4,"ind":1,"nm":"A","ip":0,"op":180,"st":0,$layerExtra"ks":$transform,"shapes":[{"ty":"gr","it":[$rect,$paint,$group]}]}"""
        return TgsCodec.writeTgs(TgsCodec.fromJson("""{"v":"5.5.2","tgs":1,"fr":60,"ip":0,"op":180,"w":512,"h":512,"layers":[$layer]}"""))
    }

    private fun gradient(start: String, type: Int = 1) =
        """{"ty":"gf","t":$type,"s":$start,"e":${fixed("[45,35]")},"o":${fixed("100")},"g":{"p":3,"k":${fixed("[0,1,0,0,0.5,0,1,0,1,0,0,1]")}}}"""

    private fun roundTrip(source: ByteArray): JsonObj {
        val project = TgsMotionInterop.toTgsMotionProject(source).projectXml
        return TgsCodec.read(TgsMotionInterop.fromTgsMotionProject(project).tgsBytes).root
    }

    private fun find(value: Any?, type: String): JsonObj? = when (value) {
        is JsonObj -> if (value.string("ty") == type) value else value.fields.values.firstNotNullOfOrNull { find(it, type) }
        is JsonArr -> value.items.firstNotNullOfOrNull { find(it, type) }
        else -> null
    }

    private fun JsonArr.numbers() = items.map { (it as JsonNum).value.toDouble() }

    private fun point(style: JsonObj, key: String) = (style.obj(key)!!["k"] as JsonArr).numbers().take(2).toDoubleArray()

    @Test fun linearGradientKeepsItsEndpoints() {
        val style = find(roundTrip(sticker(gradient(fixed("[-25,5]")))), "gf")!!
        assertArrayEquals(doubleArrayOf(-25.0, 5.0), point(style, "s"), 0.01)
        assertArrayEquals(doubleArrayOf(45.0, 35.0), point(style, "e"), 0.01)
        assertEquals(1, style.int("t"))
    }

    @Test fun radialGradientStaysRadial() {
        assertEquals(2, find(roundTrip(sticker(gradient(fixed("[10,20]"), type = 2))), "gf")!!.int("t"))
    }

    @Test fun animatedGradientPointKeepsItsKeyframes() {
        val animated = """{"a":1,"k":[{"t":0,"s":[-25,5],"o":{"x":[0.3],"y":[0]},"i":{"x":[0.7],"y":[1]}},{"t":90,"s":[0,40]}]}"""
        val style = find(roundTrip(sticker(gradient(animated))), "gf")!!
        val frames = style.obj("s")!!.arr("k")!!.items.filterIsInstance<JsonObj>()
        assertEquals(2, frames.size)
        assertEquals(90.0, frames[1].double("t")!!, 0.01)
        assertArrayEquals(doubleArrayOf(0.0, 40.0), (frames[1]["s"] as JsonArr).numbers().toDoubleArray(), 0.01)
        assertTrue(frames[0].has("o"))
    }

    @Test fun layerMaskLossIsReported() {
        val mask = """"hasMask":true,"masksProperties":[{"mode":"a","o":${fixed("100")},"pt":${fixed("""{"c":true,"v":[[0,0],[40,0],[40,40]],"i":[[0,0],[0,0],[0,0]],"o":[[0,0],[0,0],[0,0]]}""")}}],"""
        val result = TgsMotionInterop.toTgsMotionProject(sticker(gradient(fixed("[0,0]")), mask))
        assertTrue(result.warnings.any { "mask" in it })
    }
}
