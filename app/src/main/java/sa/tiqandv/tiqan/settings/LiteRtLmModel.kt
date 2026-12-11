package sa.tiqandv.tiqan.settings

import android.content.Context
import android.util.Base64
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Content
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.google.ai.edge.litertlm.OpenApiTool
import com.google.ai.edge.litertlm.ThinkingConfig
import com.google.ai.edge.litertlm.ToolCall as RtToolCall
import com.google.ai.edge.litertlm.ToolProvider
import com.google.ai.edge.litertlm.tool
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import sa.tiqandv.tiqan.core.model.Capabilities
import sa.tiqandv.tiqan.core.model.ListedModel
import sa.tiqandv.tiqan.core.model.Message
import sa.tiqandv.tiqan.core.model.ModelError
import sa.tiqandv.tiqan.core.model.ModelProtocol
import sa.tiqandv.tiqan.core.model.ModelReply
import sa.tiqandv.tiqan.core.model.Part
import sa.tiqandv.tiqan.core.model.Role
import sa.tiqandv.tiqan.core.model.StopReason
import sa.tiqandv.tiqan.core.model.StreamingChatModel
import sa.tiqandv.tiqan.core.model.ToolSpec
import java.io.File
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

private typealias RtMessage = com.google.ai.edge.litertlm.Message

object LiteRtLmStore {
    const val DEFAULT_MODEL = "gemma-4-E4B-it.litertlm"
    const val E2B_MODEL = "gemma-4-E2B-it.litertlm"

    data class CatalogEntry(
        val id: String,
        val title: String,
        val subtitle: String,
        val sizeMb: Int,
        val url: String,
        val capabilities: Capabilities,
    )

    val catalog: List<CatalogEntry> = listOf(
        CatalogEntry(
            id = DEFAULT_MODEL,
            title = "Gemma 4 E4B",
            subtitle = "شامل: رؤية الصور + تفكير + استدعاء أدوات",
            sizeMb = 3490,
            url = "https://huggingface.co/litert-community/gemma-4-E4B-it-litert-lm/resolve/main/gemma-4-E4B-it.litertlm",
            capabilities = Capabilities(toolCalls = true, vision = true, contextTokens = 32_768, reasoning = true),
        ),
        CatalogEntry(
            id = E2B_MODEL,
            title = "Gemma 4 E2B",
            subtitle = "أخف للرام: رؤية الصور + تفكير + استدعاء أدوات",
            sizeMb = 2468,
            url = "https://huggingface.co/litert-community/gemma-4-E2B-it-litert-lm/resolve/main/gemma-4-E2B-it.litertlm",
            capabilities = Capabilities(toolCalls = true, vision = true, contextTokens = 32_768, reasoning = true),
        ),
        CatalogEntry(
            id = "mobile-actions_q8_ekv1024.litertlm",
            title = "FunctionGemma 270M",
            subtitle = "نموذج قرار واستدعاء أدوات فائق السرعة",
            sizeMb = 271,
            url = "https://huggingface.co/litert-community/functiongemma-mobile-actions_q8_ekv1024.litertlm/resolve/main/mobile-actions_q8_ekv1024.litertlm",
            capabilities = Capabilities(toolCalls = true, vision = false, contextTokens = 8_192, reasoning = false),
        ),
        CatalogEntry(
            id = "SmolVLM2-500M.litertlm",
            title = "SmolVLM2 500M",
            subtitle = "رؤية الصور والمحادثة الخفيفة جداً",
            sizeMb = 346,
            url = "https://huggingface.co/litert-community/SmolVLM2-500M/resolve/main/SmolVLM2-500M.litertlm",
            capabilities = Capabilities(toolCalls = false, vision = true, contextTokens = 8_192, reasoning = false),
        ),
        CatalogEntry(
            id = "decider-0.8b_int8.litertlm",
            title = "Decider 0.8B",
            subtitle = "نموذج قرار وتوجيه ذكي",
            sizeMb = 919,
            url = "https://huggingface.co/litert-community/decider-0.8b-LiteRT/resolve/main/decider-0.8b_int8.litertlm",
            capabilities = Capabilities(toolCalls = true, vision = false, contextTokens = 8_192, reasoning = false),
        ),
        CatalogEntry(
            id = "Qwen3-1.7B_dynamic_wi4b32_afp32.litertlm",
            title = "Qwen 3 1.7B",
            subtitle = "تفكير + عربي قوي + استدعاء أدوات",
            sizeMb = 932,
            url = "https://huggingface.co/litert-community/Qwen3-1.7B/resolve/main/Qwen3-1.7B_dynamic_wi4b32_afp32.litertlm",
            capabilities = Capabilities(toolCalls = true, vision = false, contextTokens = 8_192, reasoning = true),
        ),
        CatalogEntry(
            id = "Qwen2.5-1.5B-Instruct_multi-prefill-seq_q8_ekv4096.litertlm",
            title = "Qwen 2.5 1.5B",
            subtitle = "متنوع وسريع مع دعم جيد للعربية",
            sizeMb = 1524,
            url = "https://huggingface.co/litert-community/Qwen2.5-1.5B-Instruct/resolve/main/Qwen2.5-1.5B-Instruct_multi-prefill-seq_q8_ekv4096.litertlm",
            capabilities = Capabilities(toolCalls = true, vision = false, contextTokens = 4_096, reasoning = false),
        ),
        CatalogEntry(
            id = "DeepSeek-R1-Distill-Qwen-1.5B_multi-prefill-seq_q8_ekv4096.litertlm",
            title = "DeepSeek R1 1.5B",
            subtitle = "متخصص في التفكير والمنطق",
            sizeMb = 1749,
            url = "https://huggingface.co/litert-community/DeepSeek-R1-Distill-Qwen-1.5B/resolve/main/DeepSeek-R1-Distill-Qwen-1.5B_multi-prefill-seq_q8_ekv4096.litertlm",
            capabilities = Capabilities(toolCalls = false, vision = false, contextTokens = 4_096, reasoning = true),
        ),
    )

    private val knownById = catalog.associateBy { it.id }

    fun downloadDir(context: Context): File =
        (context.getExternalFilesDir(null) ?: context.filesDir).resolve("litert-models").apply { mkdirs() }

    fun searchDirs(context: Context?): List<File> = buildList {
        context?.getExternalFilesDir(null)?.let { add(File(it, "litert-models")) }
        context?.let { add(File(it.filesDir, "litert-models")) }
        add(File("/sdcard/tiqan-models"))
        add(File("/sdcard/Download"))
    }

    fun resolveModelFile(context: Context, modelName: String): File? {
        val trimmed = modelName.trim()
        if (trimmed.isEmpty()) return null
        if (trimmed.startsWith("/")) {
            return File(trimmed).takeIf { it.isFile && it.length() > 0L }
        }
        val candidates = if (trimmed.endsWith(".litertlm", ignoreCase = true)) {
            listOf(trimmed)
        } else {
            listOf("$trimmed.litertlm", trimmed)
        }
        for (dir in searchDirs(context)) {
            for (name in candidates) {
                val f = File(dir, name)
                if (f.isFile && f.length() > 0L) return f
            }
        }
        return null
    }

    fun deleteModel(context: Context, modelName: String): Boolean {
        var deleted = false
        for (dir in searchDirs(context)) {
            val f = File(dir, modelName)
            if (f.exists() && f.delete()) deleted = true
            val part = File(dir, "$modelName.part")
            if (part.exists()) part.delete()
        }
        return deleted
    }

    suspend fun downloadModel(
        context: Context,
        entry: CatalogEntry,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit,
    ): File = withContext(Dispatchers.IO) {
        val dir = downloadDir(context)
        val target = File(dir, entry.id)
        if (target.isFile && target.length() > 0L) return@withContext target
        val part = File(dir, "${entry.id}.part")
        val existingBytes = if (part.isFile) part.length() else 0L

        val client = sa.tiqandv.tiqan.core.net.NetProxy.shared.client(
            okhttp3.OkHttpClient.Builder()
                .connectTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
                .readTimeout(120, java.util.concurrent.TimeUnit.SECONDS)
                .followRedirects(true),
        )
        val reqBuilder = okhttp3.Request.Builder().url(entry.url)
        if (existingBytes > 0L) {
            reqBuilder.header("Range", "bytes=$existingBytes-")
        }
        client.newCall(reqBuilder.build()).execute().use { resp ->
            if (!resp.isSuccessful && resp.code != 206) {
                throw IllegalStateException("HTTP ${resp.code}")
            }
            val append = resp.code == 206 && existingBytes > 0L
            val body = resp.body ?: throw IllegalStateException("Empty body")
            val contentLen = body.contentLength()
            val totalBytes = when {
                append && contentLen > 0L -> existingBytes + contentLen
                contentLen > 0L -> contentLen
                else -> entry.sizeMb.toLong() * 1024L * 1024L
            }
            var downloaded = if (append) existingBytes else 0L
            onProgress(downloaded, totalBytes)
            java.io.FileOutputStream(part, append).use { out ->
                body.byteStream().use { input ->
                    val buf = ByteArray(64 * 1024)
                    while (true) {
                        kotlinx.coroutines.currentCoroutineContext()[kotlinx.coroutines.Job]?.let {
                            if (!it.isActive) throw kotlinx.coroutines.CancellationException()
                        }
                        val read = input.read(buf)
                        if (read < 0) break
                        out.write(buf, 0, read)
                        downloaded += read
                        onProgress(downloaded, totalBytes)
                    }
                }
            }
        }
        if (!part.renameTo(target)) {
            part.copyTo(target, overwrite = true)
            part.delete()
        }
        target
    }

    fun listModels(context: Context?): List<ListedModel> {
        val customFound = linkedSetOf<String>()
        for (dir in searchDirs(context)) {
            dir.listFiles()?.forEach { file ->
                if (file.isFile && file.name.endsWith(".litertlm", ignoreCase = true) && file.length() > 0L) {
                    if (file.name !in knownById) customFound += file.name
                }
            }
        }
        val builtIn = catalog.map { e ->
            ListedModel(
                id = e.id,
                displayName = "${e.title} (${e.sizeMb} MB)",
                toolCalls = e.capabilities.toolCalls,
                vision = e.capabilities.vision,
                contextTokens = e.capabilities.contextTokens,
                reasoning = e.capabilities.reasoning,
                chat = true,
                protocols = listOf(ModelProtocol.LiteRtLm),
            )
        }
        val custom = customFound.map { id ->
            ListedModel(
                id = id,
                displayName = id,
                toolCalls = true,
                vision = true,
                contextTokens = 32_768,
                reasoning = true,
                chat = true,
                protocols = listOf(ModelProtocol.LiteRtLm),
            )
        }
        return builtIn + custom
    }

    fun downloadUrl(modelName: String): String? = knownById[modelName.trim()]?.url
}

/**
 * On-device LLM adapter backed by Google AI Edge LiteRT-LM (`.litertlm`).
 * Supports text, vision (image bytes), thinking/reasoning channels, and tool calling.
 */
class LiteRtLmModel(
    private val context: Context,
    override val name: String,
    override val capabilities: Capabilities,
) : StreamingChatModel {

    companion object {
        private val engines = ConcurrentHashMap<String, Engine>()
        private val initLock = Any()

        private fun getOrInitEngine(file: File, capabilities: Capabilities): Engine {
            val key = file.canonicalPath
            engines[key]?.let { if (it.isInitialized()) return it }
            return synchronized(initLock) {
                engines[key]?.let { if (it.isInitialized()) return it }
                val maxTokens = capabilities.contextTokens.coerceIn(2048, 32768)
                val cacheDir = File(file.parentFile ?: file.absoluteFile.parentFile, ".litert-cache").apply { mkdirs() }.absolutePath
                val engine = try {
                    Engine(
                        EngineConfig(
                            modelPath = file.absolutePath,
                            backend = Backend.CPU(),
                            visionBackend = if (capabilities.vision) Backend.GPU() else null,
                            maxNumTokens = maxTokens,
                            cacheDir = cacheDir,
                        ),
                    ).also { it.initialize() }
                } catch (_: Throwable) {
                    Engine(
                        EngineConfig(
                            modelPath = file.absolutePath,
                            backend = Backend.CPU(),
                            visionBackend = if (capabilities.vision) Backend.CPU() else null,
                            maxNumTokens = maxTokens,
                            cacheDir = cacheDir,
                        ),
                    ).also { it.initialize() }
                }
                engines[key] = engine
                engine
            }
        }
    }

    override suspend fun complete(system: String, messages: List<Message>, tools: List<ToolSpec>): ModelReply =
        completeInternal(system, messages, tools, onText = null)

    override suspend fun completeStreaming(
        system: String,
        messages: List<Message>,
        tools: List<ToolSpec>,
        onText: (String) -> Unit,
    ): ModelReply = completeInternal(system, messages, tools, onText = onText)

    private suspend fun completeInternal(
        system: String,
        messages: List<Message>,
        tools: List<ToolSpec>,
        onText: ((String) -> Unit)?,
    ): ModelReply = withContext(Dispatchers.Default) {
        val file = LiteRtLmStore.resolveModelFile(context, name)
            ?: throw ModelError.ModelNotFound(
                name,
                buildString {
                    append("ملف النموذج غير موجود على الجهاز. ضع ")
                    append(name)
                    append(" في /sdcard/Download/ أو /sdcard/tiqan-models/")
                    LiteRtLmStore.downloadUrl(name)?.let { append(" (الرابط: ").append(it).append(')') }
                },
            )

        val engine = try {
            getOrInitEngine(file, capabilities)
        } catch (t: Throwable) {
            throw ModelError.BadResponse("فشل تشغيل محرك LiteRT-LM: ${t.message}", t)
        }

        val callNameById = buildMap {
            for (msg in messages) {
                for (part in msg.parts) {
                    if (part is Part.ToolCall) put(part.id, part.name)
                }
            }
        }

        val converted = messages.mapNotNull { toRtMessage(it, callNameById) }
        val prior = if (converted.size > 1) converted.dropLast(1) else emptyList()
        val last = converted.lastOrNull() ?: RtMessage.user("hi")

        val toolProviders = tools.map { spec -> toToolProvider(spec) }
        val config = ConversationConfig(
            systemInstruction = system.takeIf { it.isNotBlank() }?.let { Contents.of(it) },
            initialMessages = prior,
            tools = toolProviders,
            automaticToolCalling = false,
            thinkingConfig = if (capabilities.reasoning) ThinkingConfig(enableThinking = true) else null,
        )

        val conversation = try {
            engine.createConversation(config)
        } catch (t: Throwable) {
            throw ModelError.BadResponse("فشل إنشاء محادثة LiteRT-LM: ${t.message}", t)
        }

        try {
            if (onText == null) {
                val reply = conversation.sendMessage(last)
                return@withContext toModelReply(reply)
            }
            val textBuf = StringBuilder()
            val thoughtBuf = StringBuilder()
            val toolCalls = mutableListOf<RtToolCall>()
            conversation.sendMessageAsync(last)
                .catch { t -> throw ModelError.BadResponse("خطأ أثناء التوليد: ${t.message}", t) }
                .collect { chunk ->
                    val chunkText = chunk.contents.toString()
                    if (chunkText.isNotEmpty()) {
                        textBuf.append(chunkText)
                        onText(textBuf.toString())
                    }
                    chunk.channels.values.forEach { ch -> if (ch.isNotEmpty()) thoughtBuf.append(ch) }
                    if (chunk.toolCalls.isNotEmpty()) toolCalls += chunk.toolCalls
                }
            val parts = buildList {
                if (thoughtBuf.isNotEmpty()) add(Part.Thinking(thoughtBuf.toString()))
                if (textBuf.isNotEmpty()) add(Part.Text(textBuf.toString()))
                for (tc in toolCalls) {
                    add(Part.ToolCall(UUID.randomUUID().toString(), tc.name, mapToJson(tc.arguments)))
                }
            }
            val stop = if (toolCalls.isNotEmpty()) StopReason.ToolUse else StopReason.EndTurn
            return@withContext ModelReply(parts, stop, usage = null)
        } catch (e: ModelError) {
            throw e
        } catch (t: Throwable) {
            throw ModelError.BadResponse("خطأ من LiteRT-LM: ${t.message}", t)
        } finally {
            runCatching { conversation.close() }
        }
    }

    private fun toRtMessage(msg: Message, callNameById: Map<String, String>): RtMessage? {
        val contents = mutableListOf<Content>()
        val toolCalls = mutableListOf<RtToolCall>()
        val thoughts = StringBuilder()
        for (part in msg.parts) {
            when (part) {
                is Part.Text -> if (part.text.isNotEmpty()) contents += Content.Text(part.text)
                is Part.Image -> {
                    val bytes = runCatching { Base64.decode(part.pngBase64, Base64.DEFAULT) }.getOrNull()
                    if (bytes != null && bytes.isNotEmpty()) contents += Content.ImageBytes(bytes)
                }
                is Part.Thinking -> if (part.text.isNotEmpty()) thoughts.append(part.text)
                is Part.ToolCall -> toolCalls += RtToolCall(part.name, jsonToMap(part.argsJson))
                is Part.ToolResult -> {
                    val toolName = callNameById[part.callId] ?: "tool"
                    contents += Content.ToolResponse(toolName, mapOf("result" to part.content, "is_error" to part.isError))
                }
            }
        }
        return when (msg.role) {
            Role.System -> if (contents.isEmpty()) null else RtMessage.system(Contents.of(contents))
            Role.User -> if (contents.isEmpty()) null else RtMessage.user(Contents.of(contents))
            Role.Assistant -> {
                val ch = if (thoughts.isNotEmpty()) mapOf("thought" to thoughts.toString()) else emptyMap()
                if (contents.isEmpty() && toolCalls.isEmpty() && ch.isEmpty()) null
                else RtMessage.model(Contents.of(contents), toolCalls, ch)
            }
            Role.Tool -> if (contents.isEmpty()) null else RtMessage.tool(Contents.of(contents))
        }
    }

    private fun toModelReply(reply: RtMessage): ModelReply {
        val parts = buildList {
            val thought = reply.channels.values.filter { it.isNotBlank() }.joinToString("\n")
            if (thought.isNotEmpty()) add(Part.Thinking(thought))
            val text = reply.contents.toString()
            if (text.isNotEmpty()) add(Part.Text(text))
            for (tc in reply.toolCalls) {
                add(Part.ToolCall(UUID.randomUUID().toString(), tc.name, mapToJson(tc.arguments)))
            }
        }
        val stop = if (reply.toolCalls.isNotEmpty()) StopReason.ToolUse else StopReason.EndTurn
        return ModelReply(parts, stop, usage = null)
    }

    private fun toToolProvider(spec: ToolSpec): ToolProvider = tool(
        object : OpenApiTool {
            override fun getToolDescriptionJsonString(): String {
                val params = runCatching { JSONObject(spec.parametersJsonSchema) }.getOrNull() ?: JSONObject()
                return JSONObject().apply {
                    put("name", spec.name)
                    put("description", spec.description)
                    put("parameters", params)
                }.toString()
            }

            override fun execute(paramsJsonString: String): String = "{}"
        },
    )

    private fun jsonToMap(json: String): Map<String, Any?> {
        val obj = runCatching { JSONObject(json) }.getOrNull() ?: return emptyMap()
        return jsonObjectToMap(obj)
    }

    private fun jsonObjectToMap(obj: JSONObject): Map<String, Any?> {
        val map = linkedMapOf<String, Any?>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            map[k] = unwrapJson(obj.get(k))
        }
        return map
    }

    private fun unwrapJson(v: Any?): Any? = when (v) {
        null, JSONObject.NULL -> null
        is JSONObject -> jsonObjectToMap(v)
        is JSONArray -> (0 until v.length()).map { unwrapJson(v.get(it)) }
        else -> v
    }

    private fun mapToJson(map: Map<String, Any?>): String = JSONObject(map).toString()
}
