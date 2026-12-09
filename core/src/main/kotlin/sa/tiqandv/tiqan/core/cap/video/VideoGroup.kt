package sa.tiqandv.tiqan.core.cap.video

import sa.tiqandv.tiqan.core.tool.AgentTool

internal object VideoGroup {
    val tools: List<AgentTool> = listOf(VideoFrames, VideoInfoTool, VideoSave(ask = true), VideoGenerate)
}
