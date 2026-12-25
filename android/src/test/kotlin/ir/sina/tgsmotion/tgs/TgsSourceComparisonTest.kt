package ir.sina.tgsmotion.tgs

import ir.sina.tgsmotion.model.Scene
import ir.sina.tgsmotion.ui.editor.TgsSourceComparison
import org.junit.Assert.assertTrue
import org.junit.Test

class TgsSourceComparisonTest {
    @Test
    fun reportsTransformOpacityAndTimingDifferencesAgainstOriginalTgs() {
        val source = TgsCodec.fromJson(
            """{
              "v":"5.7.0","fr":60,"ip":0,"op":60,"w":512,"h":512,"nm":"Source comparison",
              "layers":[
                {"ty":4,"ind":7,"nm":"Star","ip":0,"op":60,
                 "ks":{
                   "a":{"a":0,"k":[10,20]},
                   "p":{"a":0,"k":[100,200]},
                   "s":{"a":0,"k":[100,100]},
                   "r":{"a":0,"k":0},
                   "o":{"a":0,"k":100}
                 }}
              ]
            }""".trimIndent(),
        )
        val scene = Scene.parse(
            """<scene title="Imported" width="512" height="512" fps="60" totalTime="1000">
              <shape id="7" label="Star" startTime="100" endTime="900">
                <transform>
                  <location value="125,200,0"/>
                  <pivot value="10,20,0"/>
                  <scale value="1,1"/>
                  <rotation value="0"/>
                  <opacity value="0.5"/>
                </transform>
                <path d="M0 0 L10 10"/>
              </shape>
            </scene>""".trimIndent(),
        )

        val report = TgsSourceComparison.create(scene, source)
        assertTrue(report.text.contains("matched=1"))
        assertTrue(report.text.contains("Position"))
        assertTrue(report.text.contains("Opacity"))
        assertTrue(report.text.contains("Timing start"))
        assertTrue(report.json.contains("\"sourceComparison\""))
        assertTrue(report.json.contains("\"matched\":1"))
    }

    @Test
    fun reportsSourceLayersThatWereNotImported() {
        val source = TgsCodec.fromJson(
            """{"fr":30,"ip":0,"op":90,"w":512,"h":512,"layers":[
              {"ty":3,"ind":1,"nm":"Parent"},
              {"ty":4,"ind":2,"nm":"Artwork"}
            ]}""".trimIndent(),
        )
        val scene = Scene.parse(
            """<scene title="Partial" width="512" height="512" fps="30" totalTime="3000">
              <nullobj id="1" label="Parent" startTime="0" endTime="3000"/>
            </scene>""".trimIndent(),
        )
        val report = TgsSourceComparison.create(scene, source)
        assertTrue(report.text.contains("missing source matches=1"))
        assertTrue(report.text.contains("MISSING: Artwork"))
    }
}
