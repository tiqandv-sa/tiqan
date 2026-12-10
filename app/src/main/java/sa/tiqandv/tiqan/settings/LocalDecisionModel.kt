package sa.tiqandv.tiqan.settings

import android.content.Context
import kotlinx.serialization.json.JsonElement
import org.json.JSONObject
import sa.tiqandv.tiqan.core.model.Author
import sa.tiqandv.tiqan.core.model.Capabilities
import sa.tiqandv.tiqan.core.model.Message
import sa.tiqandv.tiqan.core.model.Part
import sa.tiqandv.tiqan.core.model.Role
import sa.tiqandv.tiqan.core.model.decision.DecisionChoice
import sa.tiqandv.tiqan.core.model.decision.DecisionError
import sa.tiqandv.tiqan.core.model.decision.DecisionModel

/**
 * On-device [DecisionModel] powered by LiteRT-LM (`.litertlm`).
 * Classifies a bounded state into one of the caller-provided option keys without any API key.
 */
class LocalDecisionModel(
    context: Context,
    modelName: String,
) : DecisionModel {

    private val chat = LiteRtLmModel(
        context = context.applicationContext,
        name = modelName,
        capabilities = Capabilities(
            toolCalls = false,
            vision = false,
            contextTokens = 4096,
            reasoning = false,
        ),
    )

    override suspend fun choose(
        state: JsonElement,
        instructions: String,
        options: Map<String, String>,
        applicability: String?,
    ): DecisionChoice {
        if (options.isEmpty()) throw DecisionError.InvalidRequest()
        val system = buildString {
            appendLine("You are a fast, strict decision classifier.")
            appendLine("Choose exactly one key from the allowed options and respond ONLY with valid JSON:")
            appendLine("""{"choice":"<option_key>","probability":0.95,"applicable":0.95}""")
        }
        val prompt = buildString {
            appendLine("Instructions: $instructions")
            if (!applicability.isNullOrBlank()) {
                appendLine("Applicability check: $applicability")
            }
            appendLine("Options:")
            options.forEach { (k, desc) ->
                appendLine("- $k: $desc")
            }
            appendLine("State: $state")
        }
        val reply = try {
            chat.complete(
                system = system,
                messages = listOf(Message(Role.User, listOf(Part.Text(prompt)), Author.User)),
                tools = emptyList(),
            )
        } catch (_: Throwable) {
            throw DecisionError.InvalidResponse()
        }
        val text = reply.parts.filterIsInstance<Part.Text>().joinToString("\n") { it.text }.trim()
        if (text.isEmpty()) throw DecisionError.InvalidResponse()

        val jsonStart = text.indexOf('{')
        val jsonEnd = text.lastIndexOf('}')
        if (jsonStart >= 0 && jsonEnd > jsonStart) {
            val obj = runCatching { JSONObject(text.substring(jsonStart, jsonEnd + 1)) }.getOrNull()
            if (obj != null) {
                val choice = obj.optString("choice").trim()
                if (choice in options) {
                    val prob = obj.optDouble("probability", 0.92).coerceIn(0.0, 1.0)
                    val app = if (applicability != null) obj.optDouble("applicable", 0.92).coerceIn(0.0, 1.0) else null
                    return DecisionChoice(choice, prob, app)
                }
            }
        }
        val matched = options.keys.firstOrNull { key ->
            text.contains(key, ignoreCase = true)
        } ?: throw DecisionError.InvalidResponse()
        return DecisionChoice(matched, 0.90, if (applicability != null) 0.90 else null)
    }
}
