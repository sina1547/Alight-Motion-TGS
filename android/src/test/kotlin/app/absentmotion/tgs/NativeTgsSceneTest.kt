package app.absentmotion.tgs

import app.absentmotion.tgs.json.JsonObj
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NativeTgsSceneTest {
    private val source = """{"v":"5.7.0","fr":60,"ip":0,"op":180,"w":512,"h":512,"nm":"fixture","layers":[{"ty":4,"ind":1,"nm":"shape","ip":0,"op":180,"ks":{"p":{"a":0,"k":[12,24,0]}},"shapes":[{"ty":"fl","c":{"a":0,"k":[1,0,0,1]}}],"customLayerField":{"preserve":true}}],"assets":[{"id":"asset_1","layers":[]}],"customRoot":{"keep":7}}"""

    @Test fun exposesNativeLayerPropertiesWithoutXmlSceneConversion() {
        val scene = NativeTgsScene.parse(source)
        val layer = scene.layerAt(0)!!
        assertEquals(512, scene.width)
        assertEquals(60.0, scene.frameRate, 0.0)
        assertEquals("shape", layer.name)
        assertEquals(4, layer.type)
        assertNotNull(layer.transform)
        assertNotNull(layer.shapes)
        assertEquals(3.0, scene.durationSeconds, 0.0)
    }

    @Test fun editsLayerOrderAndNamesInTheOriginalJsonTree() {
        val scene = NativeTgsScene.parse(source)
        val second = JsonObj().apply { putInt("ty", 1); putString("nm", "solid") }
        scene.addLayer(second)
        scene.renameLayer(0, "renamed")
        scene.moveLayer(1, 0)
        assertEquals("solid", scene.layerAt(0)?.name)
        assertEquals("renamed", scene.layerAt(1)?.name)
        scene.removeLayer(0)
        assertEquals(1, scene.layers.size)
    }

    @Test fun nativeEditsPreserveUnknownRootLayerAndAssetFieldsOnTgsRoundTrip() {
        val scene = NativeTgsScene.parse(source)
        scene.renameLayer(0, "edited")
        val decoded = TgsCodec.read(scene.toTgs())
        assertEquals("edited", decoded.layerAt(0)?.string("nm"))
        assertTrue(decoded.root.obj("customRoot")?.has("keep") == true)
        assertTrue(decoded.layerAt(0)?.obj("customLayerField")?.has("preserve") == true)
        assertEquals(1, decoded.root.arr("assets")?.items?.size)
    }

    @Test fun fromDocumentMakesAnIndependentEditableCopy() {
        val original = TgsCodec.fromJson(source)
        val scene = NativeTgsScene.fromDocument(original)
        scene.renameLayer(0, "copy")
        assertEquals("shape", original.layerAt(0)?.string("nm"))
        assertEquals("copy", scene.layerAt(0)?.name)
    }
}
