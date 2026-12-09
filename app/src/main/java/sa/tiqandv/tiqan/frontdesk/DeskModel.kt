package sa.tiqandv.tiqan.frontdesk

import android.content.Context
import sa.tiqandv.tiqan.core.model.ChatModel
import sa.tiqandv.tiqan.core.agent.RetryingChatModel
import sa.tiqandv.tiqan.core.model.ModelRole
import sa.tiqandv.tiqan.core.model.ModelSession
import sa.tiqandv.tiqan.settings.ModelChoice
import sa.tiqandv.tiqan.settings.ProviderStore
import sa.tiqandv.tiqan.settings.fallbackChain
import sa.tiqandv.tiqan.settings.primaryModelFor
import sa.tiqandv.tiqan.settings.modelForRoleConfig
import sa.tiqandv.tiqan.voice.model.ThinkModel
import sa.tiqandv.tiqan.voice.model.VoiceModelEnvironment
import sa.tiqandv.tiqan.voice.model.VoiceSelections

/**
 * 前台(聊天和通话)用的思考模型:按「通话方式」里选的自定/轻/主模型及其备援链构建。
 * 选了轻模型但没配时退回主模型(并按开关带上主模型备援链)。主模型都没配或自定模型未配时返回 null。
 * 一律包一层 [RetryingChatModel]:一时的故障先在同一个模型上重试,再换备援,和任务主循环同一套规则;只有一个模型也重试。
 */
fun deskModel(
    context: Context,
    session: ModelSession = ModelSession.fresh(),
    mainOverride: ModelChoice? = null,
    mainEffort: String? = null,
): ChatModel? {
    val selections = VoiceModelEnvironment.get(context).catalog.state.value.selections
    val store = ProviderStore.get(context)
    return resolveDeskModel(store, selections, session, mainOverride, mainEffort)
}

internal fun resolveDeskModel(
    store: ProviderStore,
    selections: VoiceSelections,
    session: ModelSession = ModelSession.fresh(),
    mainOverride: ModelChoice? = null,
    mainEffort: String? = null,
): ChatModel? {
    val models = resolveDeskModelList(store, selections, session, mainOverride, mainEffort)
    return if (models.isEmpty()) null else RetryingChatModel(models)
}

internal fun resolveDeskModelList(
    store: ProviderStore,
    selections: VoiceSelections,
    session: ModelSession = ModelSession.fresh(),
    mainOverride: ModelChoice? = null,
    mainEffort: String? = null,
): List<ChatModel> {
    val useChain = selections.thinkUseFallbackChain
    return when (selections.think) {
        ThinkModel.Own -> {
            val primaryId = selections.thinkOwnConfigId ?: return emptyList()
            val primary = store.modelForRoleConfig(ModelRole.Main, primaryId, session) ?: return emptyList()
            if (!useChain) return listOf(primary)
            val backups = selections.thinkOwnFallbacks
                .asSequence()
                .filter { it != primaryId }
                .distinct()
                .mapNotNull { store.modelForRoleConfig(ModelRole.Main, it, session) }
                .toList()
            listOf(primary) + backups
        }
        ThinkModel.Main -> {
            val primary = store.primaryModelFor(ModelRole.Main, session, mainOverride, mainEffort) ?: return emptyList()
            if (!useChain) return listOf(primary)
            listOf(primary) + store.fallbackChain(ModelRole.Main, session, mainOverride, mainEffort).first
        }
        ThinkModel.Light -> {
            val light = store.primaryModelFor(ModelRole.Light, session, mainOverride, mainEffort)
            if (light != null) {
                if (!useChain) return listOf(light)
                listOf(light) + store.fallbackChain(ModelRole.Light, session, mainOverride, mainEffort).first
            } else {
                val main = store.primaryModelFor(ModelRole.Main, session, mainOverride, mainEffort) ?: return emptyList()
                if (!useChain) return listOf(main)
                listOf(main) + store.fallbackChain(ModelRole.Main, session, mainOverride, mainEffort).first
            }
        }
    }
}
