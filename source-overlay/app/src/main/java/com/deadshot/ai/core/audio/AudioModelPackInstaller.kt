package com.deadshot.ai.core.audio

import android.content.Context
import android.os.StatFs
import com.k2fsa.sherpa.onnx.OnlineModelConfig
import com.k2fsa.sherpa.onnx.OnlineTransducerModelConfig
import com.deadshot.ai.core.io.CancellableFileDigest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.apache.commons.compress.compressors.bzip2.BZip2CompressorInputStream
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

data class AudioModelInstallProgress(
    val packId: String,
    val fileName: String,
    val downloadedBytes: Long,
    val totalBytes: Long,
)

data class InstalledEnvironmentalSoundModel(val modelFile: File, val labelsFile: File)\n\ndata class InstalledWakeWordModel(
    val directory: File,
    val config: OnlineModelConfig,
    val keywordsFile: File,
)

/**
 * Installs optional audio model packs into app-private storage.
 *
 * Downloads are resumable, bounded by pinned byte counts, SHA-256 verified,
 * and promoted atomically only after all required files pass validation.
 * The installer never extracts arbitrary archive paths or links.
 */
class AudioModelPackInstaller(
    context: Context,
    private val onProgress: (AudioModelInstallProgress) -> Unit = {},
) {
    private val appContext = context.applicationContext
    private val root = File(appContext.filesDir, "audio-models")
    private val mutex = Mutex()

    init {
        if (!root.exists() && !root.mkdirs()) {
            throw IOException("Could not create private audio model storage.")
        }
    }

    suspend fun installWakeWordPack(): InstalledWakeWordModel = mutex.withLock {
        withContext(Dispatchers.IO) {
            val pack = AudioModelPackCatalog.wakeWord
            val archiveSpec = pack.assets.single()
            val archive = downloadVerified(pack.id, archiveSpec)
            val target = File(root, "wake-word/deadshot-en")
            val staging = File(root, "wake-word/.deadshot-en-staging")
            val backup = File(root, "wake-word/.deadshot-en-backup")
            staging.deleteRecursively()
            if (!staging.mkdirs()) throw IOException("Could not create Wake Word staging directory.")

            try {
                extractVerifiedKwsArchive(archive, staging)
                val required = requiredKwsFiles()
                required.forEach { name ->
                    val file = File(staging, name)
                    require(file.isFile && file.length() > 0L) {
                        "Wake Word archive is missing required model file: $name"
                    }
                }
                val manifest = buildString {
                    appendLine("archive_sha256=${archiveSpec.sha256}")
                    required.forEach { name ->
                        val file = File(staging, name)
                        appendLine("$name=${CancellableFileDigest.sha256(file)}")
                    }
                }
                File(staging, VERIFIED_MARKER).writeText(manifest, Charsets.UTF_8)

                val parent = target.parentFile ?: throw IOException("Invalid Wake Word destination.")
                if (!parent.exists() && !parent.mkdirs()) throw IOException("Could not create Wake Word destination.")
                backup.deleteRecursively()
                if (target.exists() && !target.renameTo(backup)) {
                    throw IOException("Could not stage the previous Wake Word model.")
                }
                if (!staging.renameTo(target)) {
                    if (backup.exists()) backup.renameTo(target)
                    throw IOException("Could not atomically install the verified Wake Word model.")
                }
                backup.deleteRecursively()
                archive.delete()
                installedWakeWordModel(target)
            } catch (error: Throwable) {
                staging.deleteRecursively()
                throw error
            }
        }
    }

    /**
     * Installs AudioSet INT8 only when every asset has a pinned SHA-256.
     * The upstream CSV label file currently has no published SHA-256 in our
     * reviewed manifest, so this method deliberately refuses to activate it.
     */
    suspend fun installEnvironmentalSoundPack(): File = mutex.withLock {
        withContext(Dispatchers.IO) {
            val pack = AudioModelPackCatalog.environmentalSound
            require(pack.assets.isNotEmpty())
            require(pack.assets.all { !it.sha256.isNullOrBlank() && it.sizeBytes != null && it.sizeBytes > 0L }) {
                "Environmental Sound pack is blocked: the label CSV SHA-256 and exact byte count must be pinned before installation."
            }
            val staging = File(root, "environment/.staging")
            val target = File(root, "environment/audio-tagging")
            staging.deleteRecursively()
            if (!staging.mkdirs()) throw IOException("Could not create AudioTagging staging directory.")
            try {
                pack.assets.forEach { spec ->
                    val downloaded = downloadVerified(pack.id, spec)
                    val destination = File(staging, spec.fileName)
                    if (!downloaded.copyTo(destination, overwrite = true).exists()) {
                        throw IOException("Could not stage ${spec.fileName}.")
                    }
                }
                pack.assets.forEach { spec ->
                    val file = File(staging, spec.fileName)
                    require(file.length() == spec.sizeBytes)
                    require(CancellableFileDigest.sha256(file).equals(spec.sha256, true))
                }
                File(staging, VERIFIED_MARKER).writeText(
                    pack.assets.joinToString("\n") { "${it.fileName}=${it.sha256}" },
                    Charsets.UTF_8
                )
                val backup = File(root, "environment/.backup")
                backup.deleteRecursively()
                if (target.exists() && !target.renameTo(backup)) throw IOException("Could not replace old AudioTagging pack.")
                if (!staging.renameTo(target)) {
                    if (backup.exists()) backup.renameTo(target)
                    throw IOException("Could not activate verified AudioTagging pack.")
                }
                backup.deleteRecursively()
                File(target, "model.int8.onnx")
            } catch (error: Throwable) {
                staging.deleteRecursively()
                throw error
            }
        }
    }

    suspend fun isWakeWordInstalled(): Boolean = withContext(Dispatchers.IO) {
        val directory = File(root, "wake-word/deadshot-en")
        val marker = File(directory, VERIFIED_MARKER)
        if (!marker.isFile) return@withContext false
        val values = marker.readLines(Charsets.UTF_8).mapNotNull { line ->
            val split = line.indexOf('=')
            if (split <= 0) null else line.substring(0, split) to line.substring(split + 1)
        }.toMap()
        val archiveHash = AudioModelPackCatalog.wakeWord.assets.single().sha256
        if (values["archive_sha256"] != archiveHash) return@withContext false
        for (name in requiredKwsFiles()) {
            val file = File(directory, name)
            val expected = values[name] ?: return@withContext false
            if (!file.isFile || file.length() <= 0L ||
                !CancellableFileDigest.sha256(file).equals(expected, true)
            ) return@withContext false
        }
        true
    }

    suspend fun installedWakeWordModelOrNull(): InstalledWakeWordModel? = withContext(Dispatchers.IO) {
        val directory = File(root, "wake-word/deadshot-en")
        if (!isWakeWordInstalled()) return@withContext null
        installedWakeWordModel(directory)
    }

    suspend fun installedEnvironmentalSoundModelOrNull(): InstalledEnvironmentalSoundModel? = withContext(Dispatchers.IO) {
        val directory = File(root, "environment/audio-tagging")
        val marker = File(directory, VERIFIED_MARKER)
        if (!marker.isFile) return@withContext null
        val values = marker.readLines(Charsets.UTF_8).mapNotNull { line ->
            val split = line.indexOf('=')
            if (split <= 0) null else line.substring(0, split) to line.substring(split + 1)
        }.toMap()
        for (spec in AudioModelPackCatalog.environmentalSound.assets) {
            val expectedHash = spec.sha256?.takeIf { it.matches(Regex("[0-9a-fA-F]{64}")) }
                ?: return@withContext null
            val expectedSize = spec.sizeBytes ?: return@withContext null
            val file = File(directory, spec.fileName)
            if (values[spec.fileName] != expectedHash || !file.isFile ||
                file.length() != expectedSize ||
                !CancellableFileDigest.sha256(file).equals(expectedHash, true)
            ) return@withContext null
        }
        InstalledEnvironmentalSoundModel(
            modelFile = File(directory, "model.int8.onnx"),
            labelsFile = File(directory, "class_labels_indices.csv"),
        )
    }

    private fun installedWakeWordModel(directory: File): InstalledWakeWordModel {
        val modelDirectory = directory.absolutePath
        val config = OnlineModelConfig(
            transducer = OnlineTransducerModelConfig(
                encoder = "$modelDirectory/encoder-epoch-12-avg-2-chunk-16-left-64.onnx",
                decoder = "$modelDirectory/decoder-epoch-12-avg-2-chunk-16-left-64.onnx",
                joiner = "$modelDirectory/joiner-epoch-12-avg-2-chunk-16-left-64.onnx",
            ),
            tokens = "$modelDirectory/tokens.txt",
            numThreads = 1,
            provider = "cpu",
            modelType = "zipformer2",
        )
        return InstalledWakeWordModel(directory, config, File(directory, "keywords.txt"))
    }

    private suspend fun downloadVerified(packId: String, spec: VerifiedAudioAsset): File {
        val expectedSize = spec.sizeBytes
            ?: throw IOException("Missing pinned byte count for ${spec.fileName}.")
        val expectedHash = spec.sha256?.takeIf { it.matches(Regex("[0-9a-fA-F]{64}")) }
            ?: throw IOException("Missing pinned SHA-256 for ${spec.fileName}.")
        val destination = File(root, "downloads/${spec.fileName}")
        val partial = File(destination.parentFile, destination.name + ".part")
        if (!destination.parentFile!!.exists() && !destination.parentFile!!.mkdirs()) {
            throw IOException("Could not create model download directory.")
        }
        if (destination.isFile && destination.length() == expectedSize &&
            CancellableFileDigest.sha256(destination).equals(expectedHash, true)
        ) return destination

        if (destination.exists()) destination.delete()
        if (partial.length() > expectedSize) partial.delete()
        if (partial.isFile && partial.length() == expectedSize) {
            if (CancellableFileDigest.sha256(partial).equals(expectedHash, true)) {
                if (!partial.renameTo(destination)) throw IOException("Could not promote completed model download.")
                return destination
            }
            partial.delete()
        }

        val existing = partial.length()
        val free = StatFs(root.absolutePath).availableBytes
        require(free >= (expectedSize - existing) + MIN_FREE_STORAGE_BYTES) {
            "Not enough free storage. Keep at least 512 MB free on the phone."
        }

        var connection: HttpURLConnection? = null
        try {
            connection = (URL(spec.url).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = 20_000
                readTimeout = 45_000
                requestMethod = "GET"
                setRequestProperty("Accept-Encoding", "identity")
                setRequestProperty("User-Agent", "DEADSHOT-AI-Android/1.0")
                if (existing > 0L) setRequestProperty("Range", "bytes=$existing-")
            }
            val status = connection.responseCode
            if (status == 416) {
                partial.delete()
                throw IOException("Server rejected the saved partial; start the download again.")
            }
            require(status == HttpURLConnection.HTTP_OK || status == HttpURLConnection.HTTP_PARTIAL) {
                "Model server returned HTTP $status for ${spec.fileName}."
            }
            val append = existing > 0L && status == HttpURLConnection.HTTP_PARTIAL
            if (existing > 0L && !append) partial.delete()
            val offset = if (append) existing else 0L
            if (status == HttpURLConnection.HTTP_PARTIAL) {
                val range = ContentRangeParser.parse(connection.getHeaderField("Content-Range").orEmpty())
                    ?: throw IOException("Invalid Content-Range for ${spec.fileName}.")
                require(range.start == offset && range.end == expectedSize - 1L && range.total == expectedSize) {
                    "Download range does not match the pinned model size."
                }
            }
            connection.inputStream.buffered().use { input ->
                FileOutputStream(partial, append).buffered(COPY_BUFFER_BYTES).use { output ->
                    val buffer = ByteArray(COPY_BUFFER_BYTES)
                    var total = offset
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val count = input.read(buffer)
                        if (count < 0) break
                        total += count
                        require(total <= expectedSize) { "Downloaded file exceeded its pinned size." }
                        output.write(buffer, 0, count)
                        onProgress(AudioModelInstallProgress(packId, spec.fileName, total, expectedSize))
                    }
                    output.flush()
                }
            }
            require(partial.length() == expectedSize) {
                "Download incomplete. Retry later; the verified partial will be resumed."
            }
            val actualHash = CancellableFileDigest.sha256(partial)
            if (!actualHash.equals(expectedHash, true)) {
                partial.delete()
                throw IOException("SHA-256 mismatch for ${spec.fileName}; rejected download deleted.")
            }
            if (destination.exists() && !destination.delete()) throw IOException("Could not replace cached model file.")
            if (!partial.renameTo(destination)) throw IOException("Could not promote verified model file.")
            return destination
        } finally {
            connection?.disconnect()
        }
    }

    private suspend fun extractVerifiedKwsArchive(archive: File, destination: File) {
        val allowed = requiredKwsFiles().toSet()
        var totalExtracted = 0L
        val seen = HashSet<String>()
        TarArchiveInputStream(
            BZip2CompressorInputStream(BufferedInputStream(FileInputStream(archive)), true)
        ).use { tar ->
            while (true) {
                currentCoroutineContext().ensureActive()
                val entry = tar.nextTarEntry ?: break
                val rawName = entry.name.replace('\\', '/')
                require(!rawName.startsWith('/') && !Regex("(^|/)\\.\\.(/|$)").containsMatchIn(rawName)) {
                    "Unsafe path in Wake Word archive."
                }
                require(!entry.isSymbolicLink && !entry.isLink) {
                    "Links are not allowed in Wake Word model archives."
                }
                if (entry.isDirectory) continue
                require(entry.isFile) { "Unsupported archive entry type." }
                val name = rawName.substringAfterLast('/')
                if (name !in allowed) continue
                require(seen.add(name)) { "Duplicate model file in Wake Word archive: $name" }
                require(entry.size in 1..MAX_SINGLE_MODEL_FILE_BYTES) {
                    "Wake Word archive entry size is outside the allowed limit."
                }
                totalExtracted += entry.size
                require(totalExtracted <= MAX_TOTAL_MODEL_BYTES) {
                    "Wake Word archive expands beyond the allowed storage limit."
                }
                val outputFile = File(destination, name)
                FileOutputStream(outputFile).buffered().use { output ->
                    val buffer = ByteArray(COPY_BUFFER_BYTES)
                    var written = 0L
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val count = tar.read(buffer)
                        if (count < 0) break
                        written += count
                        require(written <= entry.size && written <= MAX_SINGLE_MODEL_FILE_BYTES) {
                            "Wake Word archive entry expanded beyond its declared size."
                        }
                        output.write(buffer, 0, count)
                    }
                    require(written == entry.size) { "Truncated Wake Word model archive entry." }
                }
            }
        }
        require(seen.containsAll(allowed)) {
            "Wake Word archive did not contain every required model file."
        }
    }

    private fun requiredKwsFiles() = listOf(
        "encoder-epoch-12-avg-2-chunk-16-left-64.onnx",
        "decoder-epoch-12-avg-2-chunk-16-left-64.onnx",
        "joiner-epoch-12-avg-2-chunk-16-left-64.onnx",
        "tokens.txt",
        "keywords.txt",
    )

    companion object {
        private const val VERIFIED_MARKER = ".deadshot-audio-verified"
        private const val COPY_BUFFER_BYTES = 128 * 1024
        private const val MIN_FREE_STORAGE_BYTES = 512L * 1024L * 1024L
        private const val MAX_SINGLE_MODEL_FILE_BYTES = 32L * 1024L * 1024L
        private const val MAX_TOTAL_MODEL_BYTES = 64L * 1024L * 1024L
    }
}
