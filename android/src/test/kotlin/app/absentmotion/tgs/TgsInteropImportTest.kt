package app.absentmotion.tgs

import app.absentmotion.model.Scene
import app.absentmotion.model.XmlNode
import ir.sina.tgsstudio.AbsentMotionTgsInterop
import java.io.ByteArrayOutputStream
import java.util.zip.GZIPOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TgsInteropImportTest {
    @Test
    fun importsParametricShapesWithNativeGeometryAndAnimatedLayerRotation() {
        val json = """
            {
              "v":"5.7.0","fr":60,"ip":0,"op":180,"w":512,"h":512,"nm":"TGS import regression",
              "layers":[
                {
                  "ty":4,"ind":1,"nm":"Rectangle","ip":0,"op":180,
                  "ks":{
                    "a":{"a":0,"k":[0,0]},"p":{"a":0,"k":[100,120]},"s":{"a":0,"k":[100,100]},"o":{"a":0,"k":100},
                    "r":{"a":1,"k":[{"t":0,"s":[0],"e":[0]},{"t":180,"s":[0]}]}
                  },
                  "shapes":[{"ty":"gr","it":[
                    {"ty":"rc","s":{"a":0,"k":[120,80]},"p":{"a":0,"k":[0,0]},"r":{"a":0,"k":0}},
                    {"ty":"fl","c":{"a":0,"k":[1,0,0,1]},"o":{"a":0,"k":100},"r":1},
                    {"ty":"tr","a":{"a":0,"k":[0,0]},"p":{"a":0,"k":[0,0]},"s":{"a":0,"k":[100,100]},"r":{"a":0,"k":0},"o":{"a":0,"k":100}}
                  ]}]
                },
                {
                  "ty":4,"ind":2,"nm":"Ellipse","ip":0,"op":180,
                  "ks":{"a":{"a":0,"k":[0,0]},"p":{"a":0,"k":[256,256]},"s":{"a":0,"k":[100,100]},"r":{"a":0,"k":0},"o":{"a":0,"k":100}},
                  "shapes":[{"ty":"gr","it":[
                    {"ty":"el","s":{"a":0,"k":[90,90]},"p":{"a":0,"k":[0,0]}},
                    {"ty":"fl","c":{"a":0,"k":[0,0,1,1]},"o":{"a":0,"k":100},"r":1},
                    {"ty":"tr","a":{"a":0,"k":[0,0]},"p":{"a":0,"k":[0,0]},"s":{"a":0,"k":[100,100]},"r":{"a":0,"k":0},"o":{"a":0,"k":100}}
                  ]}]
                }
              ]
            }
        """.trimIndent()
        val compressed = ByteArrayOutputStream().also { output ->
            GZIPOutputStream(output).use { it.write(json.toByteArray(Charsets.UTF_8)) }
        }.toByteArray()

        val converted = AbsentMotionTgsInterop.toAbsentMotionProject(compressed, "regression")
        val xml = converted.projectXml.toString(Charsets.UTF_8)
        assertTrue("Rectangle must retain its native shape style", xml.contains("s=\".rect\""))
        assertTrue("Ellipse must retain its native shape style", xml.contains("s=\".circle\""))
        assertTrue("Layer rotation keyframes must survive conversion", xml.contains("<rotation><kf"))

        val scene = Scene(XmlNode.parse(xml))
        assertEquals(2, scene.layers.size)
        assertEquals(".rect", scene.layers.single { it.node["label"] == "Rectangle" }.node["s"])
        assertEquals(".circle", scene.layers.single { it.node["label"] == "Ellipse" }.node["s"])
        assertTrue(scene.layers.all { it.node.child("fillColor") != null })
    }
}
