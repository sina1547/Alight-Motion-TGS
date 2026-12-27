package ir.sina.tgsmotion.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TrackMatteTest {
    @Test fun allTrackMatteModesAreStoredAndEnableTheMatteStack() {
        val modes = listOf("alpha-matte", "alpha-inverted-matte", "luma-matte", "luma-inverted-matte")
        val layer = Layer(XmlNode("shape", mapOf("id" to "2")))

        modes.forEach { mode ->
            val matte = layer.withTrackMatte(mode)
            assertEquals(mode, matte.node["blending"])
            assertEquals("true", matte.node["clippingMask"])
        }
    }

    @Test fun switchingAwayFromTrackMatteClearsItsStackFlag() {
        val layer = Layer(XmlNode("shape", mapOf("id" to "2")))
            .withTrackMatte("alpha-matte")
            .withBlend("screen")

        assertEquals("screen", layer.node["blending"])
        assertNull(layer.node["clippingMask"])
    }

    @Test fun unsupportedTrackMatteModeIsRejected() {
        val layer = Layer(XmlNode("shape", mapOf("id" to "2")))
        val rejected = runCatching { layer.withTrackMatte("mask") }.isFailure
        assertTrue(rejected)
    }
}
