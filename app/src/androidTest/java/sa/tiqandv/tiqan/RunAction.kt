package sa.tiqandv.tiqan

import sa.tiqandv.tiqan.core.action.ActionExecutor
import sa.tiqandv.tiqan.core.action.ActionRecorder
import sa.tiqandv.tiqan.core.action.Origin
import sa.tiqandv.tiqan.core.action.execution
import sa.tiqandv.tiqan.core.safety.guard.OperationGuards
import sa.tiqandv.tiqan.core.model.Part
import sa.tiqandv.tiqan.core.run.record.RunSink
import sa.tiqandv.tiqan.core.tool.ToolDispatcher
import sa.tiqandv.tiqan.core.tool.ToolExecution

/** 设备测试里直接做一个工具调用:和产品一样经执行入口(不配确认关卡,不等锁屏)。 */
suspend fun ToolDispatcher.runAction(call: Part.ToolCall): ToolExecution =
    ActionExecutor(this, OperationGuards(), null, gate = {}, recorder = ActionRecorder(RunSink.NONE)).run(call, Origin.Model(0)).execution()
