package ir.sina.tgsstudio.interop

import java.io.File
import java.io.FileOutputStream
import java.io.IOException

/**
 * Durable JSON backing store for native TGS documents.
 *
 * The stored representation is the Lottie JSON document itself. GZIP/TGS is only
 * produced at the interchange boundary; no XML representation is created here.
 */
class NativeTgsProjectStore(private val directory: File) {
    init {
        require(directory.exists() || directory.mkdirs()) {
            "Unable to create native TGS project directory."
        }
        require(directory.isDirectory) { "Native TGS project path is not a directory." }
    }

    fun save(projectId: String, session: NativeTgsSession) {
        val target = documentFile(projectId)
        val temporary = File(directory, "${target.name}.tmp")
        val bytes = session.exportJson().toByteArray(Charsets.UTF_8)
        try {
            FileOutputStream(temporary).use { output ->
                output.write(bytes)
                output.fd.sync()
            }
            if (target.exists() && !target.delete()) {
                throw IOException("Unable to replace the previous native TGS document.")
            }
            if (!temporary.renameTo(target)) {
                throw IOException("Unable to commit the native TGS document.")
            }
        } finally {
            if (temporary.exists()) temporary.delete()
        }
    }

    fun load(projectId: String): NativeTgsSession? {
        val file = documentFile(projectId)
        if (!file.isFile) return null
        val json = file.readText(Charsets.UTF_8)
        return NativeTgsEngine.parseJson(json)
    }

    fun delete(projectId: String): Boolean {
        val file = documentFile(projectId)
        return !file.exists() || file.delete()
    }

    private fun documentFile(projectId: String): File {
        require(projectId.matches(Regex("[A-Za-z0-9_-]{1,96}"))) {
            "Invalid native TGS project identifier."
        }
        return File(directory, "$projectId.lottie.json")
    }
}
