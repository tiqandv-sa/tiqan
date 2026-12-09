package sa.tiqandv.tiqan.core.cap.transcribe

import sa.tiqandv.tiqan.core.tool.AgentTool

internal object TranscribeGroup {
    val tools: List<AgentTool> = listOf(AudioTranscribe)
}
