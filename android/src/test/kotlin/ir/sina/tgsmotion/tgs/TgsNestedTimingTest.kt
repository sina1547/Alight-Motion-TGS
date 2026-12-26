package ir.sina.tgsmotion.tgs

import ir.sina.tgsstudio.TgsMotionInterop
import ir.sina.tgsstudio.document.json.JsonArr
import ir.sina.tgsstudio.document.json.JsonObj
import ir.sina.tgsstudio.parser.TgsCodec
import org.junit.Assert.assertEquals
import org.junit.Test

class TgsNestedTimingTest {
    @Test fun nestedSceneStartsWhereItsClipStarts() {
        val ks = """{"p":{"a":0,"k":[0,0,0]},"a":{"a":0,"k":[0,0,0]},"s":{"a":0,"k":[100,100,100]},"r":{"a":0,"k":0},"o":{"a":0,"k":100}}"""
        val shapes = """[{"ty":"gr","it":[{"ty":"rc","p":{"a":0,"k":[256,256]},"s":{"a":0,"k":[100,100]},"r":{"a":0,"k":0}},{"ty":"fl","c":{"a":0,"k":[1,0,0,1]},"o":{"a":0,"k":100}},{"ty":"tr","p":{"a":0,"k":[0,0]},"a":{"a":0,"k":[0,0]},"s":{"a":0,"k":[100,100]},"r":{"a":0,"k":0},"o":{"a":0,"k":100}}]}]"""
        val child = """{"ty":4,"ind":1,"ip":0,"op":120,"st":0,"ks":$ks,"shapes":$shapes}"""
        val parent = """{"ty":0,"ind":1,"nm":"Pre","refId":"c","w":512,"h":512,"ip":30,"op":150,"st":30,"ks":$ks}"""
        val source = TgsCodec.writeTgs(TgsCodec.fromJson("""{"v":"5.5.2","tgs":1,"fr":60,"ip":0,"op":180,"w":512,"h":512,"assets":[{"id":"c","layers":[$child]}],"layers":[$parent]}"""))

        val project = TgsMotionInterop.toTgsMotionProject(source).projectXml
        val root = TgsCodec.read(TgsMotionInterop.fromTgsMotionProject(project).tgsBytes).root

        val nested = findPrecompositionOfShapes(root)
        assertEquals(30.0, nested.double("ip")!!, 0.01)
        assertEquals(30.0, nested.double("st")!!, 0.01)
    }

    private fun findPrecompositionOfShapes(root: JsonObj): JsonObj =
        ((root.arr("assets")?.items.orEmpty().filterIsInstance<JsonObj>()) + root)
            .flatMap { it.arr("layers")!!.items.filterIsInstance<JsonObj>() }
            .first { it.string("nm") == "Pre" }
}
