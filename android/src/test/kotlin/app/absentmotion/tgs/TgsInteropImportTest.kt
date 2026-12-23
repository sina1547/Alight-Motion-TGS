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

    @Test
    fun importsComplexParentedGradientAndTrimGroupsAsAnEditableNestedScene() {
        val json = """
            {
              "v":"5.7.0","fr":60,"ip":0,"op":60,"w":512,"h":512,"nm":"Complex nested import",
              "layers":[
                {
                  "ty":4,"ind":2,"parent":1,"nm":"Complex child","ip":0,"op":60,
                  "ks":{"a":{"a":0,"k":[-40,25]},"p":{"a":0,"k":[256,256]},"s":{"a":0,"k":[100,100]},"r":{"a":0,"k":0},"o":{"a":0,"k":100}},
                  "shapes":[
                    {"ty":"gr","nm":"Gradient fill and stroke","it":[
                      {"ty":"sh","ks":{"a":0,"k":{"i":[[0,0],[0,0],[0,0]],"o":[[0,0],[0,0],[0,0]],"v":[[-20,-20],[20,-20],[0,20]],"c":true}}},
                      {"ty":"gf","g":{"p":3,"k":{"a":0,"k":[0,1,0,0,0.5,0,1,0,1,0,0,1]}},"s":{"a":1,"k":[{"t":0,"s":[-20,-20]},{"t":60,"s":[20,-20]}]},"e":{"a":0,"k":[20,20]},"t":1},
                      {"ty":"gs","g":{"p":2,"k":{"a":0,"k":[0,1,1,1,1,0,0,0]}},"s":{"a":0,"k":[-20,0]},"e":{"a":0,"k":[20,0]},"t":1,"w":{"a":0,"k":4}},
                      {"ty":"tm","m":1,"s":{"a":1,"k":[{"t":0,"s":[0]},{"t":60,"s":[35]}]},"e":{"a":1,"k":[{"t":0,"s":[0]},{"t":60,"s":[100]}]},"o":{"a":0,"k":0}},
                      {"ty":"tr","a":{"a":0,"k":[0,0]},"p":{"a":0,"k":[0,0]},"s":{"a":0,"k":[100,100]},"r":{"a":0,"k":0},"o":{"a":0,"k":100}}
                    ]},
                    {"ty":"gr","nm":"Second gradient","it":[
                      {"ty":"sh","ks":{"a":0,"k":{"i":[[0,0],[0,0],[0,0]],"o":[[0,0],[0,0],[0,0]],"v":[[-10,-10],[10,-10],[0,10]],"c":true}}},
                      {"ty":"gf","g":{"p":2,"k":{"a":0,"k":[0,0,0,1,1,1,0,1]}},"s":{"a":0,"k":[-10,0]},"e":{"a":0,"k":[10,0]},"t":1},
                      {"ty":"tr","a":{"a":0,"k":[0,0]},"p":{"a":0,"k":[0,0]},"s":{"a":0,"k":[100,100]},"r":{"a":0,"k":0},"o":{"a":0,"k":100}}
                    ]}
                  ]
                },
                {
                  "ty":3,"ind":1,"nm":"Parent null","ip":0,"op":60,
                  "ks":{"a":{"a":0,"k":[15,-12]},"p":{"a":0,"k":[220,180]},"s":{"a":0,"k":[100,100]},"r":{"a":0,"k":20},"o":{"a":0,"k":100}}
                }
              ]
            }
        """.trimIndent()
        val compressed = ByteArrayOutputStream().also { output ->
            GZIPOutputStream(output).use { it.write(json.toByteArray(Charsets.UTF_8)) }
        }.toByteArray()

        val converted = AbsentMotionTgsInterop.toAbsentMotionProject(compressed, "Complex nested import")
        val xml = converted.projectXml.toString(Charsets.UTF_8)
        val scene = Scene(XmlNode.parse(xml))
        val child = scene.layers.single { it.node["label"] == "Complex child" }.node
        val descendants = buildList {
            fun visit(node: XmlNode) {
                add(node)
                node.children.forEach(::visit)
            }
            visit(child)
        }

        assertEquals(2, converted.importedLayers)
        assertEquals(0, converted.skippedLayers)
        assertEquals("embedScene", child.name)
        assertEquals("1", child["parent"])
        assertEquals("true", child["lottieParentTransform"])
        assertEquals(2, descendants.count { it.name == "embedScene" } - 1)
        assertEquals(3, descendants.count { it.name == "gradient" })
        assertEquals(2, descendants.count { it.name == "trimPath" })
        assertTrue("Animated gradient endpoints must survive conversion", descendants.any { it.name == "start" && it.child("kf") != null })
        assertTrue("Nested group transforms must be centered", descendants.any { it.name == "location" && it["value"] == "256.000000,256.000000,0" })
        assertTrue("Layer duration must remain one second", xml.contains("totalTime=\"1000\""))
    }

    @Test
    fun importsNestedAndAnimatedLottieBezierPathsIntoNativeSceneXml() {
        val json = """
            {
              "v":"5.7.0","fr":60,"ip":0,"op":60,"w":512,"h":512,"nm":"Path import regression",
              "layers":[{
                "ty":4,"ind":1,"nm":"Vector artwork","ip":0,"op":60,
                "ks":{"a":0,"k":{"a":[0,0],"p":[256,256],"s":[100,100],"r":0,"o":100}},
                "shapes":[{
                  "ty":"gr","nm":"Nested group","it":[
                    {"ty":"sh","nm":"Animated path","ks":{"a":1,"k":[
                      {"t":0,"s":[{"i":[[0,0],[0,0],[0,0]],"o":[[0,0],[0,0],[0,0]],"v":[[0,0],[10,0],[10,10]],"c":true}],"o":{"x":0.333,"y":0},"i":{"x":0.667,"y":1}},
                      {"t":60,"s":[{"i":[[0,0],[0,0],[0,0]],"o":[[0,0],[0,0],[0,0]],"v":[[0,0],[20,0],[20,20]],"c":true}],"i":{"x":0.667,"y":1}}
                    ]}},
                    {"ty":"sh","nm":"Static path","ks":{"a":0,"k":{"i":[[0,0],[0,0],[0,0]],"o":[[0,0],[0,0],[0,0]],"v":[[30,30],[40,30],[40,40]],"c":true}}},
                    {"ty":"fl","c":{"a":0,"k":[1,0,0,1]}},
                    {"ty":"tr","a":{"a":0,"k":[0,0]},"p":{"a":0,"k":[0,0]},"s":{"a":0,"k":[100,100]},"r":{"a":0,"k":0},"o":{"a":0,"k":100}}
                  ]
                }]
              }]
            }
        """.trimIndent()
        val compressed = ByteArrayOutputStream().also { output ->
            GZIPOutputStream(output).use { it.write(json.toByteArray(Charsets.UTF_8)) }
        }.toByteArray()

        val converted = AbsentMotionTgsInterop.toAbsentMotionProject(compressed, "Path regression")
        val xml = converted.projectXml.toString(Charsets.UTF_8)
        assertEquals(1, converted.importedLayers)
        assertEquals(0, converted.skippedLayers)
        assertTrue("Animated Bezier geometry must not be discarded", xml.contains("<path><contour"))
        assertTrue("Static nested vertex arrays must produce a path", xml.contains("<path d=") && xml.contains("M 30.000000 30.000000"))

        val scene = Scene(XmlNode.parse(xml))
        assertEquals(1, scene.layers.size)
        val paths = scene.layers.single().node.children.filter { it.name == "path" }
        assertTrue("Native scene parser must retain the editable contour", paths.any { it.child("contour") != null })
        assertTrue("Native scene parser must retain the static SVG path", paths.any { it["d"]?.contains("M 30.000000 30.000000") == true })
    }

    @Test
    fun importsNestedLottieParentsAndNonZeroAnchorsWithoutLosingHierarchy() {
        val json = """
            {
              "v":"5.7.0","fr":60,"ip":0,"op":120,"w":512,"h":512,"nm":"Nested parent regression",
              "layers":[
                {
                  "ty":4,"ind":3,"parent":2,"nm":"Child","ip":0,"op":120,
                  "ks":{
                    "a":{"a":0,"k":[13,-17]},"p":{"a":0,"k":[80,90]},"s":{"a":0,"k":[100,100]},"o":{"a":0,"k":100},
                    "r":{"a":1,"k":[{"t":0,"s":[0],"e":[35]},{"t":120,"s":[35]}]}
                  },
                  "shapes":[{"ty":"gr","it":[
                    {"ty":"rc","s":{"a":0,"k":[40,30]},"p":{"a":0,"k":[0,0]},"r":{"a":0,"k":0}},
                    {"ty":"fl","c":{"a":0,"k":[1,0,0,1]}},
                    {"ty":"tr","a":{"a":0,"k":[0,0]},"p":{"a":0,"k":[0,0]},"s":{"a":0,"k":[100,100]},"r":{"a":0,"k":0},"o":{"a":0,"k":100}}
                  ]}]
                },
                {
                  "ty":4,"ind":2,"parent":1,"nm":"Middle","ip":0,"op":120,
                  "ks":{"a":{"a":0,"k":[-30,45]},"p":{"a":0,"k":[30,40]},"s":{"a":0,"k":[100,100]},"r":{"a":0,"k":-20},"o":{"a":0,"k":100}},
                  "shapes":[{"ty":"gr","it":[
                    {"ty":"el","s":{"a":0,"k":[24,24]},"p":{"a":0,"k":[0,0]}},
                    {"ty":"fl","c":{"a":0,"k":[0,0,1,1]}},
                    {"ty":"tr","a":{"a":0,"k":[0,0]},"p":{"a":0,"k":[0,0]},"s":{"a":0,"k":[100,100]},"r":{"a":0,"k":0},"o":{"a":0,"k":100}}
                  ]}]
                },
                {
                  "ty":3,"ind":1,"nm":"Root null","ip":0,"op":120,
                  "ks":{"a":{"a":0,"k":[50,-60]},"p":{"a":0,"k":[200,200]},"s":{"a":0,"k":[100,100]},"r":{"a":0,"k":15},"o":{"a":0,"k":100}}
                }
              ]
            }
        """.trimIndent()
        val compressed = ByteArrayOutputStream().also { output ->
            GZIPOutputStream(output).use { it.write(json.toByteArray(Charsets.UTF_8)) }
        }.toByteArray()

        val converted = AbsentMotionTgsInterop.toAbsentMotionProject(compressed, "Nested parent regression")
        val xml = converted.projectXml.toString(Charsets.UTF_8)

        assertEquals("All three layers must be imported", 3, converted.importedLayers)
        assertEquals("No supported layer may be silently dropped", 0, converted.skippedLayers)
        assertTrue("Child layer ID must survive import", xml.contains("id=\"3\""))
        assertTrue("Middle layer ID must survive import", xml.contains("id=\"2\""))
        assertTrue("Parent 2 linkage must survive import", xml.contains("parent=\"2\""))
        assertTrue("Parent 1 linkage must survive import", xml.contains("parent=\"1\""))
        assertTrue("Lottie parent transform marker must survive import", xml.contains("lottieParentTransform=\"true\""))
        assertTrue("Negative and non-zero anchors must survive import",
            xml.contains("<pivot value=\"-30.000000,45.000000\"") &&
            xml.contains("<pivot value=\"13.000000,-17.000000\""))
        assertTrue("Animated child rotation must survive import", xml.contains("<rotation><kf"))
        val scene = Scene(XmlNode.parse(xml))
        assertEquals(3, scene.layers.size)
        assertTrue("The imported scene must contain vector shape layers", scene.layers.any { it.node["s"] == ".rect" || it.node["s"] == ".circle" })
    }


    @Test
    fun unsupportedIntersectMergeKeepsBothContoursAndReportsLosslessFallback() {
        val json = """
            {
              "v":"5.7.0","fr":60,"ip":0,"op":60,"w":512,"h":512,"nm":"Intersect fallback",
              "layers":[{
                "ty":4,"ind":1,"nm":"Intersecting outlines","ip":0,"op":60,
                "ks":{"a":{"a":0,"k":[0,0]},"p":{"a":0,"k":[256,256]},"s":{"a":0,"k":[100,100]},"r":{"a":0,"k":0},"o":{"a":0,"k":100}},
                "shapes":[{"ty":"gr","it":[
                  {"ty":"rc","s":{"a":0,"k":[120,100]},"p":{"a":0,"k":[-20,0]},"r":{"a":0,"k":0}},
                  {"ty":"rc","s":{"a":0,"k":[100,120]},"p":{"a":0,"k":[20,0]},"r":{"a":0,"k":0}},
                  {"ty":"mm","mm":4},
                  {"ty":"fl","c":{"a":0,"k":[0.2,0.6,0.9,1]},"o":{"a":0,"k":100},"r":1},
                  {"ty":"tr","a":{"a":0,"k":[0,0]},"p":{"a":0,"k":[0,0]},"s":{"a":0,"k":[100,100]},"r":{"a":0,"k":0},"o":{"a":0,"k":100}}
                ]}]
              }]
            }
        """.trimIndent()
        val compressed = ByteArrayOutputStream().also { output ->
            GZIPOutputStream(output).use { it.write(json.toByteArray(Charsets.UTF_8)) }
        }.toByteArray()

        val converted = AbsentMotionTgsInterop.toAbsentMotionProject(compressed, "Intersect fallback")
        val xml = converted.projectXml.toString(Charsets.UTF_8)
        val scene = Scene(XmlNode.parse(xml))
        val layer = scene.layers.single { it.node["label"] == "Intersecting outlines" }

        assertEquals(1, converted.importedLayers)
        assertEquals(0, converted.skippedLayers)
        assertTrue(converted.warnings.any { it.contains("merge-path mode 4") })
        val retainedPathCount = buildList {
            fun collect(node: XmlNode) {
                if (node.name == "path") add(node)
                node.children.forEach(::collect)
            }
            collect(layer.node)
        }.size
        assertTrue("Both original contours must remain in the editable scene", retainedPathCount >= 2)
    }

}
