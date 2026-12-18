package app.absentmotion

import app.absentmotion.model.*
import org.junit.Assert.*
import org.junit.Test

class NestedSceneTimeTest {
    private val scene = Scene.parse("""<scene width="200" height="200" fps="60"><embedScene id="1" startTime="2000" endTime="3999"><scene fps="24" totalTime="1999" retime="off">
        <text id="2" font="nested-font" startTime="0" endTime="1999"><effect id="com.alightcreative.effects.textspacing"><property name="letterspacing"><kf t="0" v="0"/><kf t="1" v="1"/></property></effect></text>
        <embedScene id="3" startTime="500" endTime="1500"><scene fps="30" totalTime="1000" retime="off"><text id="4" font="second-font" startTime="0" endTime="1000"/></scene></embedScene>
        <shape id="5" startTime="0" endTime="1999" fillType="media" fillVideo="clip"/>
        </scene></embedScene></scene>""")

    @Test fun allNestedFontsAreResolvedEvenBeforeTheirLayersStart() {
        assertEquals(listOf("nested-font", "second-font"), scene.fontNames())
    }

    @Test fun nestedTextUsesEachContainingScenesTimeAndFrameRate() {
        val seen = mutableMapOf<Long, Pair<Int, Double>>()
        scene.node.mapTimedLayers(scene.fps, 2600.0) { layer, fps, time -> seen[layer.id] = fps to time; layer.node }
        assertEquals(24 to 600.0, seen[2])
        assertEquals(30 to 100.0, seen[4])
    }

    @Test fun videoTracksExposeLocalTimeAndSkipInactiveAncestors() {
        val track = scene.layerTracks().single { it.layer.id == 5L }
        assertNull(track.timeAt(1000.0, true))
        assertEquals(600.0, track.timeAt(2600.0, true)!!.ms, 0.0)
        assertNull(track.timeAt(4000.0, true))
    }

    @Test fun blankRetimingRejectsFramesPastTheNestedScene() {
        val group = scene.layers.single()
        val nested = group.nested!!
        val blank = group.copy(node = group.node.withChild("scene", nested.node.with("retime", "blank")))
        assertEquals(-1.0, blank.nestedTime(4500.0, 60).ms, 0.0)
    }

    @Test fun hostTimeInvertsTheGroupsOwnClock() {
        val group = scene.layers.single()
        val cut = group.copy(node = group.node.with("inTime", "500"))
        assertEquals(1000.0, cut.nestedTime(2500.0, 60, quantize = false).ms, 0.0)
        assertEquals(2500.0, cut.nestedHostTime(1000.0, 60), 0.0)
        val half = cut.copy(node = cut.node.with("speed", "0.5"))
        assertEquals(500.0, half.nestedTime(2500.0, 60, quantize = false).ms, 0.0)
        assertEquals(2500.0, half.nestedHostTime(500.0, 60), 0.0)
    }

    @Test fun hostTimeInvertsAStretchedGroup() {
        val group = scene.layers.single()
        val long = group.copy(node = group.node.with("endTime", "5999").withChild("scene", group.nested!!.node.with("retime", "stretch")))
        for (host in listOf(2000.0, 3000.0, 4500.0, 5800.0)) {
            val inner = long.nestedTime(host, 60, quantize = false).ms
            assertEquals(host, long.nestedHostTime(inner, 60), 1.0)
        }
    }

    @Test fun importedIntegerTimelineMetadataRetainsTheFullSceneAndLayerDuration() {
        val imported = Scene.parse("""<scene width="512" height="512" fps="60" totalTime="3000">
            <shape id="1" startTime="0" endTime="3000"/>
        </scene>""")
        assertEquals(60, imported.fps)
        assertEquals(3000, imported.totalTime)
        assertEquals(3000, imported.layers.single().endTime)
    }

    @Test fun multiStopGradientModelRetainsEveryStopWhenEditedAndSaved() {
        val imported = Scene.parse("""<scene width="512" height="512" fps="60" totalTime="3000">
            <shape id="1" startTime="0" endTime="3000" fillType="gradient">
                <gradient type="linear" startColor="#FFFF0000" endColor="#FF0000FF"
                    stops="0.000000:#FFFF0000;0.500000:#FF00FF00;1.000000:#FF0000FF" start="0,0" end="1,0"/>
            </shape>
        </scene>""")
        val layer = imported.layers.single()
        assertEquals(3, layer.gradient.stops.size)
        assertEquals(0xFF00FF00.toInt(), layer.gradient.stops[1].color)

        val updated = layer.withGradient(layer.gradient.copy(stops = layer.gradient.stops + GradientStop(0.75f, 0xFFFFFF00.toInt())))
        val encoded = updated.node.child("gradient")?.get("stops")
        assertTrue(encoded.orEmpty().contains("0.75"))
        assertEquals(4, updated.gradient.stops.size)
    }


    @Test fun tgsInteropPreservesTimelinePrimitivePlacementAndAllGradientStops() {
        val json = """{"v":"5.5.0","fr":60,"ip":0,"op":180,"w":512,"h":512,"layers":[
            {"ddd":0,"ind":1,"ty":4,"nm":"Gradient rectangle","sr":1,
             "ks":{"o":{"a":0,"k":100},"r":{"a":0,"k":0},"p":{"a":0,"k":[256,256,0]},"a":{"a":0,"k":[0,0,0]},"s":{"a":0,"k":[100,100,100]}},
             "ip":0,"op":180,"st":0,"bm":0,"shapes":[
               {"ty":"gr","nm":"Group","it":[
                 {"ty":"rc","d":1,"s":{"a":0,"k":[40,20]},"p":{"a":0,"k":[20,30]},"r":{"a":0,"k":0},"nm":"Rectangle"},
                 {"ty":"gf","nm":"Gradient Fill","o":{"a":0,"k":100},"r":1,"bm":0,"t":1,
                  "g":{"p":3,"k":{"a":0,"k":[0,1,0,0,0.5,0,1,0,1,0,0,1,0,1,0.5,1,1,1]}},
                  "s":{"a":0,"k":[-100,0]},"e":{"a":0,"k":[100,0]}},
                 {"ty":"tr","a":{"a":0,"k":[0,0]},"p":{"a":0,"k":[100,100]},"s":{"a":0,"k":[100,100]},"r":{"a":0,"k":0},"o":{"a":0,"k":100}}
               ]}
             ]}
        ]}"""
        val compressed = java.io.ByteArrayOutputStream().also { output ->
            java.util.zip.GZIPOutputStream(output).use { it.write(json.toByteArray(Charsets.UTF_8)) }
        }.toByteArray()

        val converted = ir.sina.tgsstudio.AbsentMotionTgsInterop.toAbsentMotionProject(compressed, "Interop regression")
        val xml = String(converted.projectXml, Charsets.UTF_8)
        val scene = Scene.parse(xml)

        assertEquals(1, converted.importedLayers)
        assertEquals(60, scene.fps)
        assertEquals(3000, scene.totalTime)

        val outerLayer = scene.layers.single()
        assertEquals(3000, outerLayer.endTime)
        assertEquals("intrinsic", outerLayer.fillType)

        val groupScene = Scene.parse(outerLayer.node.child("scene")!!.toXml())
        val groupLayer = groupScene.layers.single()
        assertEquals("embedScene", groupLayer.node.name)
        assertEquals("356.000000,356.000000", groupLayer.node.child("transform")?.child("location")?.get("value"))

        val styleScene = Scene.parse(groupLayer.node.child("scene")!!.toXml())
        val gradientLayer = styleScene.layers.single()
        assertEquals("gradient", gradientLayer.fillType)
        assertEquals(3, gradientLayer.gradient.stops.size)
        assertEquals("256.000000,256.000000,0", gradientLayer.node.child("transform")?.child("location")?.get("value"))
        assertTrue(xml.contains("""d="M 0.000000 20.000000"""))
    }

}
