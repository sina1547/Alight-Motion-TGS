package app.absentmotion.tgs

import ir.sina.tgsstudio.interop.NativeTgsEngine
import ir.sina.tgsstudio.interop.NativeTgsProjectStore
import java.io.ByteArrayInputStream
import java.nio.file.Files
import ir.sina.tgsstudio.parser.TgsCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NativeTgsEngineTest {
    private val source = """
        {
          "v":"5.5.2","fr":60,"ip":0,"op":180,"w":512,"h":512,
          "nm":"native-engine-regression",
          "customRoot":{"keep":"root"},
          "layers":[
            {"ddd":0,"ind":1,"ty":3,"nm":"timed-null","sr":1,"ks":{
              "o":{"a":0,"k":100},
              "r":{"a":0,"k":0},
              "p":{"a":0,"k":[256,256,0]},
              "a":{"a":0,"k":[0,0,0]},
              "s":{"a":0,"k":[100,100,100]}
            },"ip":0,"op":180,"st":0,"customLayer":{"keep":"layer"}}
          ]
        }
    """.trimIndent()

    @Test fun directJsonOpenKeepsRealDurationAndUnknownFields() {
        val session = NativeTgsEngine.parseJson(source)
        assertEquals(180.0, session.durationFrames, 0.0)
        assertEquals(3.0, session.durationSeconds, 0.0)
        assertEquals(60.0, session.frameRate, 0.0)
        assertTrue(session.exportJson().contains("\"customRoot\""))
        assertTrue(session.exportJson().contains("\"customLayer\""))
    }

    @Test fun streamingTgsOpenPreservesDocumentWithoutCallerBuffering() {
        val original = NativeTgsEngine.parseJson(source)
        val stream = ByteArrayInputStream(original.exportTgs())
        val reopened = NativeTgsEngine.open(stream)

        assertEquals(512, reopened.width)
        assertEquals(512, reopened.height)
        assertEquals(180.0, reopened.durationFrames, 0.0)
        assertEquals(3.0, reopened.durationSeconds, 0.0)
    }

    @Test(expected = IllegalArgumentException::class)
    fun streamingTgsOpenRejectsEmptyInput() {
        NativeTgsEngine.open(ByteArrayInputStream(byteArrayOf()))
    }

    @Test fun directTgsRoundTripDoesNotUseProjectXml() {
        val original = NativeTgsEngine.parseJson(source)
        val tgs = original.exportTgs()
        assertTrue(TgsCodec.isGzip(tgs))
        val reopened = NativeTgsEngine.open(tgs)
        assertEquals(180.0, reopened.durationFrames, 0.0)
        assertEquals(3.0, reopened.durationSeconds, 0.0)
        assertTrue(reopened.exportJson().contains("\"customRoot\""))
        assertTrue(reopened.exportJson().contains("\"customLayer\""))
    }

    @Test fun nativeRendererBuildsAtRequestedFrame() {
        val session = NativeTgsEngine.parseJson(source)
        session.sceneAt(90.0)
        session.sceneAt(179.0)
        assertEquals(180.0, session.durationFrames, 0.0)
    }

    @Test fun nativeRendererProducesVectorPreviewDirectlyFromTgsDocument() {
        val json = """{
          "v":"5.7.0","fr":60,"ip":0,"op":60,"w":512,"h":512,
          "layers":[{
            "ty":4,"ind":1,"nm":"red-rectangle","ip":0,"op":60,
            "ks":{"a":{"a":0,"k":[0,0]},"p":{"a":0,"k":[256,256]},"s":{"a":0,"k":[100,100]},"r":{"a":0,"k":0},"o":{"a":0,"k":100}},
            "shapes":[{"ty":"gr","it":[
              {"ty":"rc","s":{"a":0,"k":[120,80]},"p":{"a":0,"k":[0,0]},"r":{"a":0,"k":0}},
              {"ty":"fl","c":{"a":0,"k":[1,0,0,1]},"o":{"a":0,"k":100},"r":1},
              {"ty":"tr","a":{"a":0,"k":[0,0]},"p":{"a":0,"k":[0,0]},"s":{"a":0,"k":[100,100]},"r":{"a":0,"k":0},"o":{"a":0,"k":100}}
            ]}]
          }]
        }""".trimIndent()
        val svg = NativeTgsEngine.parseJson(json).renderSvgAt(30.0)
        assertTrue(svg.startsWith("<svg"))
        assertTrue(svg.contains("<path"))
        assertTrue(svg.contains("#ff0000"))
    }

    @Test fun nativeEditingOperationsMutateLottieDocument() {
        val session = NativeTgsEngine.parseJson(source)
        session.renameLayer(0, "Renamed")
        session.setLayerVisible(0, false)
        session.setLayerOpacity(0, 42.0)
        session.setLayerPosition(0, 300.0, 220.0)
        session.setLayerScale(0, 125.0, 90.0)
        session.setLayerRotation(0, 15.0)
        session.setLayerAnchor(0, 8.0, 9.0)
        session.setLayerTiming(0, 2.0, 170.0, 1.0, 1.0)
        assertEquals("Renamed", session.layerNames.single())
        val output = session.exportJson()
        assertTrue(output.contains("\"nm\":\"Renamed\""))
        assertTrue(output.contains("\"ip\":2.0"))
        assertTrue(output.contains("\"op\":170.0"))
        assertTrue(output.contains("\"customLayer\""))
    }

    @Test fun playheadIsClampedToDocumentWorkArea() {
        val session = NativeTgsEngine.parseJson(source)
        assertEquals(0.0, session.setFrame(-10.0), 0.0)
        assertEquals(180.0, session.setFrame(200.0), 0.0)
    }

    @Test(expected = IllegalArgumentException::class)
    fun invalidLayerIndexIsRejected() {
        NativeTgsEngine.parseJson(source).renameLayer(1, "invalid")
    }

    @Test fun nativeProjectStoreRestoresCompressedTgsWithoutXmlConversion() {
        val directory = Files.createTempDirectory("native-tgs-store").toFile()
        try {
            val store = NativeTgsProjectStore(directory)
            val original = NativeTgsEngine.parseJson(source)
            store.save("project_108", original)

            val savedFile = directory.resolve("project_108.tgs")
            assertTrue(savedFile.isFile)
            val storedBytes = savedFile.readBytes()
            assertTrue(TgsCodec.isGzip(storedBytes))
            val storedDocument = TgsCodec.read(storedBytes)
            assertTrue(storedDocument.root.obj("customRoot")?.has("keep") == true)

            val restored = store.load("project_108")
            assertEquals(512, restored?.width)
            assertEquals(180.0, restored?.durationFrames ?: -1.0, 0.0)
            assertEquals(60.0, restored?.frameRate ?: -1.0, 0.0)
            assertTrue(restored?.exportJson()?.contains("\"customLayer\"") == true)
            assertTrue(store.delete("project_108"))
            assertTrue(store.load("project_108") == null)
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test(expected = IllegalArgumentException::class)
    fun nativeProjectStoreRejectsPathTraversalIdentifiers() {
        NativeTgsProjectStore(Files.createTempDirectory("native-tgs-store-invalid").toFile())
            .load("../outside")
    }
    @Test fun editedDocumentRoundTripsThroughCompressedTgsWithoutLosingLayerChanges() {
        val original = NativeTgsEngine.parseJson(source)
        original.renameLayer(0, "Round-trip layer")
        original.setLayerVisible(0, false)
        original.setLayerOpacity(0, 37.0)
        original.setLayerPosition(0, 123.0, 234.0)
        original.setLayerRotation(0, 27.0)
        original.setLayerTiming(0, 5.0, 175.0, 2.0, 1.0)

        val reopened = NativeTgsEngine.open(original.exportTgs())
        val exported = reopened.exportJson()

        assertEquals("Round-trip layer", reopened.layerNames.single())
        assertTrue(exported.contains("\\"nm\\":\\"Round-trip layer\\""))
        assertTrue(exported.contains("\\"ip\\":5.0"))
        assertTrue(exported.contains("\\"op\\":175.0"))
        assertTrue(exported.contains("\\"customRoot\\""))
        assertTrue(exported.contains("\\"customLayer\\""))
    }

}
