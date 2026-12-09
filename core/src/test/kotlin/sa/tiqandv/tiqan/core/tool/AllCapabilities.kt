package sa.tiqandv.tiqan.core.tool

import sa.tiqandv.tiqan.core.assembly.toolDispatcher
import sa.tiqandv.tiqan.core.calls.PhoneCallPort
import sa.tiqandv.tiqan.core.calls.PhoneCallTask
import sa.tiqandv.tiqan.core.cap.audio.AudioPort
import sa.tiqandv.tiqan.core.cap.image.ImagePort
import sa.tiqandv.tiqan.core.cap.image.SavedImage
import sa.tiqandv.tiqan.core.cap.image.StoredImage
import sa.tiqandv.tiqan.core.cap.sandbox.FakeSandbox
import sa.tiqandv.tiqan.core.cap.transcribe.TranscribePort
import sa.tiqandv.tiqan.core.cap.transcribe.Transcript
import sa.tiqandv.tiqan.core.cap.web.FakeWebPort
import sa.tiqandv.tiqan.core.model.GeneratedImage
import sa.tiqandv.tiqan.core.model.ImageCapabilities
import sa.tiqandv.tiqan.core.model.ImageReference
import sa.tiqandv.tiqan.core.model.ImageRequest
import sa.tiqandv.tiqan.core.model.ImageResponse
import sa.tiqandv.tiqan.core.model.SavedAudio
import sa.tiqandv.tiqan.core.model.StoredAudio
import sa.tiqandv.tiqan.core.model.TtsCapabilities
import sa.tiqandv.tiqan.core.model.TtsRequest
import sa.tiqandv.tiqan.core.model.TtsResponse
import kotlinx.serialization.json.JsonObject

/** 每个能力都给了端口的工具分发器(端口不真做事,读类调用碰到会报错):要看全部工具、全部组的测试用。 */
internal fun allCapabilitiesDispatcher() = toolDispatcher(FakeScreen(), web = FakeWebPort(), sandbox = FakeSandbox(), workspace = { "w" }, audio = NoAudioPort, audioSaveEnabled = true, audioSpeakTool = true, transcribe = NoTranscribePort,
            image = NoImagePort, imageSaveEnabled = true, video = NoVideoPort, videoGeneration = NoVideoGeneration, root = object : sa.tiqandv.tiqan.core.cap.root.RootPort {
            override suspend fun run(command: String, timeoutMs: Long) = sa.tiqandv.tiqan.core.cap.root.RootRun.Unavailable
        }, deviceFiles = object : sa.tiqandv.tiqan.core.cap.devicefiles.DeviceFilesPort {
            override suspend fun search(query: sa.tiqandv.tiqan.core.workspace.DeviceFileSearchQuery): sa.tiqandv.tiqan.core.workspace.DeviceFileSearchResult = error("read call reached device files")
            override suspend fun list(path: String?, cursor: String?, limit: Int): sa.tiqandv.tiqan.core.cap.devicefiles.DeviceFilePage = error("read call reached device files")
            override suspend fun importFile(path: String, workspace: String): sa.tiqandv.tiqan.core.workspace.DeviceFileImport = error("read call reached device files")
        }, phoneCalls = object : PhoneCallPort {
            override suspend fun state() = JsonObject(emptyMap())
            override suspend fun dial(number: String, simId: String?, task: PhoneCallTask?, ownerConversationId: String?) = JsonObject(emptyMap())
            override suspend fun answer(callId: String) = JsonObject(emptyMap())
            override suspend fun hangup(callId: String) = JsonObject(emptyMap())
            override suspend fun takeover() = JsonObject(emptyMap())
        }, phoneData = object : sa.tiqandv.tiqan.core.cap.phonedata.PhoneDataPort {
            override suspend fun read(kind: String, args: JsonObject): JsonObject = error("read call reached phone data")
            override suspend fun write(kind: String, args: JsonObject): JsonObject = error("read call reached phone data")
            override suspend fun sendSms(to: String, text: String, sim: String?): JsonObject = error("read call reached phone data")
        }, mediaImporter = sa.tiqandv.tiqan.core.cap.phonedata.MediaImporter { _, _ -> error("read call reached media import") }, channelOwner = object : sa.tiqandv.tiqan.core.cap.channel.ChannelOwnerPort {
            override fun channels() = emptyList<String>()
            override suspend fun send(text: String, channel: String?) = sa.tiqandv.tiqan.core.cap.channel.ChannelOwnerResult(sa.tiqandv.tiqan.core.cap.channel.ChannelOwnerResult.Status.Unavailable)
        }, miniapps = NoMiniApps)

private object NoVideoPort : sa.tiqandv.tiqan.core.cap.video.VideoPort {
        override suspend fun info(path: String) = sa.tiqandv.tiqan.core.cap.video.VideoInfo(path, null, 0, 0, "video/mp4", 0, false)
        override suspend fun frames(path: String, count: Int) = emptyList<sa.tiqandv.tiqan.core.cap.video.VideoFrame>()
        override suspend fun saveToMovies(path: String, name: String?) = sa.tiqandv.tiqan.core.cap.video.SavedVideo("Movies/Mika/x.mp4", "content://x", 0)
    }

private object NoVideoGeneration : sa.tiqandv.tiqan.core.cap.video.VideoGenerationPort {
        override val modelName = "test-video"
        override val capabilities = sa.tiqandv.tiqan.core.model.VideoCapabilities()
        override suspend fun generate(
            request: sa.tiqandv.tiqan.core.cap.video.VideoGenerationRequest,
            onStage: suspend (sa.tiqandv.tiqan.core.model.VideoJobStage) -> Unit,
        ) =
            sa.tiqandv.tiqan.core.cap.video.VideoTake("/workspace/out/video/x.mp4", null, 0, 0, null)
    }

private object NoTranscribePort : TranscribePort {
        override suspend fun transcribe(path: String, language: String?) = Transcript("")
    }

private object NoAudioPort : AudioPort {
        override val modelName = "test-voice"
        override val capabilities = TtsCapabilities(maxChars = 100, formats = setOf("wav"))
        override suspend fun synthesize(request: TtsRequest) = TtsResponse(ByteArray(0), "audio/wav")
        override suspend fun store(response: TtsResponse, nameHint: String?, text: String) = StoredAudio("/workspace/out/audio/x.wav", 0, "audio/wav")
        override suspend fun saveToMusic(path: String, name: String?) = SavedAudio("Music/Mika/x.wav", "content://x", 0)
        override suspend fun speak(request: TtsRequest) {}
    }

private object NoMiniApps : sa.tiqandv.tiqan.core.miniapp.MiniAppPort {
        override fun list(): List<sa.tiqandv.tiqan.core.miniapp.IndexApp> = error("read call reached mini apps")
        override fun card(id: String): String? = error("read call reached mini apps")
        override fun file(id: String, path: String): String? = error("read call reached mini apps")
        override fun query(id: String, action: String?, sql: String?, params: JsonObject, forModel: Boolean): sa.tiqandv.tiqan.core.miniapp.ActionResult =
            error("read call reached mini apps")
        override suspend fun run(id: String, action: String, params: JsonObject, source: String, allowAsk: Boolean, page: sa.tiqandv.tiqan.core.miniapp.PageCaller?): sa.tiqandv.tiqan.core.miniapp.ActionResult =
            error("read call reached mini apps")
        override fun undo(id: String, batch: Long, source: String): sa.tiqandv.tiqan.core.miniapp.ActionResult = error("read call reached mini apps")
        override fun batchOf(id: String, table: String, row: Long): Long? = error("read call reached mini apps")
        override suspend fun save(req: sa.tiqandv.tiqan.core.miniapp.SaveRequest): sa.tiqandv.tiqan.core.miniapp.SaveOutcome = error("read call reached mini apps")
        override fun boundTo(conversationId: String): String? = null
        override fun signals(id: String, signals: Set<String>) {}
    }

private object NoImagePort : ImagePort {
        override val modelName = "test-image"
        override val capabilities = ImageCapabilities(supportsEdit = true, maxReferences = 1, maxCount = 1)
        override suspend fun generate(request: ImageRequest) = ImageResponse(emptyList())
        override suspend fun readReference(path: String) = ImageReference(ByteArray(0), "image/png")
        override suspend fun store(image: GeneratedImage, nameHint: String?, prompt: String) = StoredImage("/workspace/out/images/x.png", 0, 0, 0)
        override suspend fun saveToGallery(path: String, name: String?) = SavedImage("Pictures/Mika/x.png", "content://x", 0)
    }
