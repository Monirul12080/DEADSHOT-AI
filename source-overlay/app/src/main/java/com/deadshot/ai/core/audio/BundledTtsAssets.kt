package com.deadshot.ai.core.audio

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.IOException
import java.security.MessageDigest

data class BundledTtsModelInfo(
    val id: String,
    val name: String,
    val languages: List<String>,
    val license: String,
    val voices: List<String>,
    val modelAsset: String,
    val runtimeStatus: String
)

/**
 * Verifies and materializes model files that were bundled into app/src/main/assets/tts.
 *
 * The catalogue deliberately distinguishes bundled weights from a validated runtime:
 * an asset being present does not mean its frontend/inference adapter is ready.
 */
class BundledTtsAssets(context: Context) {
    private val appContext = context.applicationContext
    private val assetRoot = "tts"
    private val installRoot = File(appContext.filesDir, "tts-models").apply {
        if (!exists() && !mkdirs()) throw IOException("Could not create private TTS model storage.")
    }

    val isBundled: Boolean
        get() = runCatching {
            appContext.assets.open("$assetRoot/asset-manifest.json").use { true }
        }.getOrDefault(false)

    fun models(): List<BundledTtsModelInfo> {
        val manifest = readManifest() ?: return emptyList()
        val modelArray = manifest.optJSONArray("models") ?: return emptyList()
        val status = manifest.optJSONObject("runtime_status") ?: JSONObject()
        return buildList {
            for (index in 0 until modelArray.length()) {
                val item = modelArray.optJSONObject(index) ?: continue
                val id = item.optString("id")
                if (id.isBlank()) continue
                add(
                    BundledTtsModelInfo(
                        id = id,
                        name = item.optString("name", id),
                        languages = item.optJSONArray("language").toStringList(),
                        license = item.optString("license"),
                        voices = item.optJSONArray("voices").toStringList(),
                        modelAsset = item.optString("model_asset"),
                        runtimeStatus = status.optString(id.replace('-', '_'), "RUNTIME_STATUS_UNKNOWN")
                    )
                )
            }
        }
    }

    /**
     * Copies one manifested asset into app-private storage and verifies exact size
     * and SHA-256 before exposing the destination path to a runtime.
     */
    suspend fun materializeVerified(relativeAssetPath: String): File = withContext(Dispatchers.IO) {
        requireSafeRelativePath(relativeAssetPath)
        val manifest = readManifest()
            ?: throw IOException("Bundled TTS manifest is missing from this APK.")
        val records = manifest.optJSONArray("files")
            ?: throw IOException("Bundled TTS manifest has no file index.")
        var expectedSize = -1L
        var expectedSha = ""
        var found = false
        for (index in 0 until records.length()) {
            val record = records.optJSONObject(index) ?: continue
            if (record.optString("path") == relativeAssetPath) {
                expectedSize = record.optLong("size_bytes", -1L)
                expectedSha = record.optString("sha256")
                found = true
                break
            }
        }
        require(found && expectedSize >= 0L && expectedSha.matches(Regex("[0-9a-fA-F]{64}"))) {
            "Requested TTS asset is not present in the signed APK manifest."
        }

        val destination = File(installRoot, relativeAssetPath)
        if (destination.isFile && destination.length() == expectedSize &&
            sha256(destination).equals(expectedSha, ignoreCase = true)
        ) {
            return@withContext destination
        }
        val parent = destination.parentFile ?: throw IOException("Invalid TTS asset destination.")
        if (!parent.exists() && !parent.mkdirs()) throw IOException("Could not create TTS asset directory.")
        val temporary = File(parent, destination.name + ".part")
        temporary.delete()

        appContext.assets.open("$assetRoot/$relativeAssetPath").buffered().use { input ->
            temporary.outputStream().buffered().use { output ->
                val buffer = ByteArray(64 * 1024)
                var total = 0L
                while (true) {
                    val read = input.read(buffer)
                    if (read < 0) break
                    total += read
                    if (total > expectedSize) throw IOException("TTS asset exceeded its manifested size.")
                    output.write(buffer, 0, read)
                }
                output.flush()
                if (total != expectedSize) throw IOException("TTS asset size did not match the manifest.")
            }
        }
        if (!sha256(temporary).equals(expectedSha, ignoreCase = true)) {
            temporary.delete()
            throw IOException("TTS asset SHA-256 did not match the signed manifest.")
        }
        if (destination.exists() && !destination.delete()) {
            temporary.delete()
            throw IOException("Could not replace the previous TTS asset.")
        }
        if (!temporary.renameTo(destination)) {
            temporary.delete()
            throw IOException("Could not atomically install the verified TTS asset.")
        }
        destination
    }

    fun bundledSizeBytes(): Long =
        readManifest()?.optLong("total_size_bytes", 0L) ?: 0L

    private fun readManifest(): JSONObject? = runCatching {
        appContext.assets.open("$assetRoot/asset-manifest.json").bufferedReader(Charsets.UTF_8).use {
            JSONObject(it.readText())
        }
    }.getOrNull()

    private fun requireSafeRelativePath(path: String) {
        require(path.isNotBlank() && !path.startsWith("/") &&
            path.split('/').none { it.isBlank() || it == "." || it == ".." } &&
            !path.contains('\\')
        ) { "Unsafe TTS asset path." }
    }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        FileInputStream(file).buffered().use { input ->
            val buffer = ByteArray(128 * 1024)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private fun org.json.JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        return buildList {
            for (index in 0 until length()) {
                val value = optString(index)
                if (value.isNotBlank()) add(value)
            }
        }
    }
}
