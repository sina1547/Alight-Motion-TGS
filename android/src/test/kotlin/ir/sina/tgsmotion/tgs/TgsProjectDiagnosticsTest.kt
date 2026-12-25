package ir.sina.tgsmotion.tgs

import ir.sina.tgsmotion.model.Scene
import ir.sina.tgsmotion.ui.editor.TgsProjectDiagnostics
import org.junit.Assert.assertTrue
import org.junit.Test

class TgsProjectDiagnosticsTest {
    @Test
    fun reportIncludesProjectLayersTransformsTextAndBlendAttributes() {
        val scene = Scene.parse(
            """<scene title="diagnostic-test" width="512" height="512" fps="60" totalTime="3000">
                <shape id="11" label="masked-shape" startTime="0" endTime="3000" blending="mask">
                    <transform>
                        <location value="256,256,0"/>
                        <pivot value="12,18,0"/>
                        <scale value="1,1"/>
                        <opacity value="0.5"/>
                    </transform>
                    <path d="M0 0 L10 10"/>
                </shape>
                <text id="12" label="sample-text" startTime="0" endTime="3000">
                    <content>Hello 🌍</content>
                    <transform><location value="20,30,0"/></transform>
                </text>
            </scene>""",
        )

        val report = TgsProjectDiagnostics.create(scene)
        assertTrue(report.json.contains("\"title\":\"diagnostic-test\""))
        assertTrue(report.json.contains("\"pivot\":[12.0, 18.0, 0.0]"))
        assertTrue(report.json.contains("\"blendMaskAttributes\":{\"blending\":\"mask\"}"))
        assertTrue(report.text.contains("sample-text"))
        assertTrue(report.text.contains("Text layers: 1"))
        assertTrue(report.json.contains("\"textCodePoints\":7"))
        assertTrue(report.json.contains("\"rootLayers\":2"))
        assertTrue(report.json.contains("\"sampledValues\":["))
        assertTrue(report.json.contains("\"keyframeTimesMs\":["))
        assertTrue(report.text.contains("FRAME SAMPLES"))
    }
}
