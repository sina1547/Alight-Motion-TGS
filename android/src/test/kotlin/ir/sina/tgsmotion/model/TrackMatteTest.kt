package ir.sina.tgsmotion.model

import org.junit.Assert.assertEquals
import org.junit.Test

class TrackMatteTest {
    @Test fun allFourTrackMatteTokensAreStoredAsBlendModes() {
        val modes = listOf("mask", "inverted mask", "luma mask", "inverted luma mask")
        val layer = Layer(XmlNode("shape", mapOf("id" to "2")))

        modes.forEach { mode ->
            assertEquals(mode, layer.withBlend(mode).blend)
        }
    }

    @Test fun excludeRemainsASeparateBlendMode() {
        val layer = Layer(XmlNode("shape", mapOf("id" to "2"))).withBlend("exclude")
        assertEquals("exclude", layer.blend)
    }
}
