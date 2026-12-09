package sa.tiqandv.tiqan.core.cap.transcribe

import sa.tiqandv.tiqan.core.capability.Capability
import sa.tiqandv.tiqan.core.capability.CapabilityKey
import sa.tiqandv.tiqan.core.capability.CapabilityStatus
import sa.tiqandv.tiqan.core.capability.PromptEnv
import sa.tiqandv.tiqan.core.prompt.Prompts
import sa.tiqandv.tiqan.core.tool.AgentTool
import sa.tiqandv.tiqan.core.tool.ToolContext

/** 转写能力:把工作区里的音频文件转成文字;动态端口由目录和执行按当前选择过滤。 */
const val TRANSCRIBE = "transcribe"

internal class TranscribeCapability(
    private val fixedPort: TranscribePort? = null,
    private val portProvider: (() -> TranscribePort?)? = null,
) : Capability {
    override val id = TRANSCRIBE
    override val folds = true
    override val dynamicAvailability: Boolean get() = portProvider != null

    val port: TranscribePort? get() = if (portProvider != null) portProvider.invoke() else fixedPort

    override fun status(): CapabilityStatus =
        if (port != null) CapabilityStatus.Available else CapabilityStatus.Unavailable("no transcription model")

    override fun tools(): List<AgentTool> = TranscribeGroup.tools

    override fun sections(env: PromptEnv): List<String> =
        if (env.isOpen(id) && tools().any { it.name in env.offered }) listOf(env.gate(Prompts.capability(TRANSCRIBE))) else emptyList()

    override fun onTaskStart(ctx: ToolContext) {
        ctx[KEY] = this
    }

    companion object {
        val KEY = CapabilityKey<TranscribeCapability>(TRANSCRIBE)
    }
}
