package sa.tiqandv.tiqan.voice.model.adapters

import android.content.Context
import android.os.Build
import com.k2fsa.sherpa.onnx.OfflineTts
import com.k2fsa.sherpa.onnx.OfflineTtsConfig
import com.k2fsa.sherpa.onnx.OfflineTtsModelConfig
import com.k2fsa.sherpa.onnx.OfflineTtsVitsModelConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import sa.tiqandv.tiqan.core.model.TtsCapabilities
import sa.tiqandv.tiqan.core.model.TtsModel
import sa.tiqandv.tiqan.core.model.TtsRequest
import sa.tiqandv.tiqan.core.model.TtsResponse
import sa.tiqandv.tiqan.voice.model.ResolvedVoiceModel
import sa.tiqandv.tiqan.voice.model.TtsProtocol
import sa.tiqandv.tiqan.voice.model.VoiceCapability
import sa.tiqandv.tiqan.voice.model.VoiceModelError
import sa.tiqandv.tiqan.voice.ondevice.EngineOptions
import sa.tiqandv.tiqan.voice.ondevice.InstalledVoicePack
import sa.tiqandv.tiqan.voice.ondevice.VoicePackCatalog
import sa.tiqandv.tiqan.voice.ondevice.VoicePackEntry
import sa.tiqandv.tiqan.voice.ondevice.VoicePackStore
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.ConcurrentHashMap
import java.util.zip.ZipInputStream

/**
 * Offline VITS/Piper TTS adapter powered by sherpa-onnx (`OfflineTts`).
 */
class OnDeviceTtsAdapter(
    private val catalog: () -> VoicePackCatalog,
    private val store: VoicePackStore,
) : TtsAdapter {
    override val protocol = TtsProtocol.OnDevice

    private val cache = ConcurrentHashMap<String, OfflineTts>()

    override fun create(context: Context, model: ResolvedVoiceModel, capabilities: TtsCapabilities): TtsModel {
        if ("arm64-v8a" !in Build.SUPPORTED_ABIS) {
            throw VoiceModelError.Unsupported(VoiceCapability.TTS, "sherpa-onnx needs arm64-v8a")
        }
        val packId = model.ttsBinding(protocol).endpoint.ifBlank { model.model.id }
        val entry = entry(packId)
        val pack = installed(entry)
        return object : TtsModel {
            override val name: String = model.model.id
            override val capabilities: TtsCapabilities = capabilities
            override suspend fun synthesize(request: TtsRequest): TtsResponse = withContext(Dispatchers.Default) {
                val tts = cache.computeIfAbsent(packId) { loadTts(pack) }
                val speed = request.speed?.takeIf { it > 0f } ?: 1.0f
                val generated = synchronized(tts) {
                    tts.generate(request.text, 0, speed)
                }
                if (generated.samples.isEmpty()) {
                    throw VoiceModelError.Unsupported(VoiceCapability.TTS, "Offline TTS returned empty audio for ${entry.id}")
                }
                val wav = encodeWav(generated.samples, generated.sampleRate)
                TtsResponse(wav, "audio/wav")
            }
        }
    }

    private fun entry(packId: String): VoicePackEntry =
        catalog().entry(packId) ?: throw VoiceModelError.PackMissing(packId)

    private fun installed(entry: VoicePackEntry): InstalledVoicePack =
        store.installed(entry) ?: store.installedAny(entry) ?: throw VoiceModelError.PackMissing(entry.id)

    private fun loadTts(pack: InstalledVoicePack): OfflineTts {
        val modelFile = pack.file("model")
        val tokensFile = pack.file("tokens")
        val dataZip = pack.file("data")
        val dataDir = File(pack.dir, "espeak-ng-data")
        if (!dataDir.isDirectory || dataDir.list().isNullOrEmpty()) {
            extractZip(dataZip, pack.dir)
        }
        val vits = OfflineTtsVitsModelConfig(
            model = modelFile.absolutePath,
            tokens = tokensFile.absolutePath,
            dataDir = dataDir.absolutePath,
        )
        val modelCfg = OfflineTtsModelConfig(
            vits = vits,
            numThreads = EngineOptions.default().threads,
        )
        return OfflineTts(assetManager = null, config = OfflineTtsConfig(model = modelCfg))
    }

    private fun extractZip(zipFile: File, targetDir: File) {
        ZipInputStream(zipFile.inputStream().buffered()).use { zis ->
            val rootCanonical = targetDir.canonicalPath + File.separator
            while (true) {
                val ze = zis.nextEntry ?: break
                val out = File(targetDir, ze.name)
                if (!out.canonicalPath.startsWith(rootCanonical)) continue
                if (ze.isDirectory) {
                    out.mkdirs()
                } else {
                    out.parentFile?.mkdirs()
                    out.outputStream().buffered().use { os -> zis.copyTo(os) }
                }
                zis.closeEntry()
            }
        }
    }

    private fun encodeWav(samples: FloatArray, sampleRate: Int): ByteArray {
        val dataBytes = samples.size * 2
        val out = ByteArrayOutputStream(44 + dataBytes)
        val hdr = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
        hdr.put("RIFF".toByteArray(Charsets.US_ASCII))
        hdr.putInt(36 + dataBytes)
        hdr.put("WAVEfmt ".toByteArray(Charsets.US_ASCII))
        hdr.putInt(16)
        hdr.putShort(1)
        hdr.putShort(1)
        hdr.putInt(sampleRate)
        hdr.putInt(sampleRate * 2)
        hdr.putShort(2)
        hdr.putShort(16)
        hdr.put("data".toByteArray(Charsets.US_ASCII))
        hdr.putInt(dataBytes)
        out.write(hdr.array())
        val pcmBuf = ByteBuffer.allocate(dataBytes).order(ByteOrder.LITTLE_ENDIAN)
        for (f in samples) {
            val s = (f * 32767f).coerceIn(-32768f, 32767f).toInt().toShort()
            pcmBuf.putShort(s)
        }
        out.write(pcmBuf.array())
        return out.toByteArray()
    }
}
