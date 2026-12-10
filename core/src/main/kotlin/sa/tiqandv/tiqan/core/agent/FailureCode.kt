package sa.tiqandv.tiqan.core.agent

import sa.tiqandv.tiqan.core.model.ModelError
import sa.tiqandv.tiqan.core.net.ProxyFailure

/**
 * 程序生成的任务失败、停止原因:结构化的码加参数,界面按码取本地化文案(app 的 `localizeTaskFailure`)。
 * core 不替界面选语言;[FailureTexts] 是界面装进来的翻译,没装(命令行评测、单测)时用 [fallback] 的中文。
 * 参数里的服务端原话、模型名、服务商名原样带着,不翻译。
 */
sealed interface FailureCode {
    data class StepLimit(val maxSteps: Int) : FailureCode
    /** 收尾时进度已完成,模型却没给出结果。 */
    data object CloseoutNoResult : FailureCode
    data class NoNewData(val limit: Int) : FailureCode
    data object NoAnswer : FailureCode
    data object ToolCallAsText : FailureCode
    /** 不是 [ModelError] 的模型调用异常;[detail] 是异常原话。 */
    data class ModelException(val detail: String) : FailureCode
    /** 守卫叫停;[code] 是守卫的码(原样显示),[why] 是说明。 */
    data class GuardStop(val code: String, val why: GuardWhy) : FailureCode

    data object ModelAuth : FailureCode
    data object IllegalHeader : FailureCode
    data object QuotaExceeded : FailureCode
    data class TaskBudget(val limit: Long) : FailureCode
    data class DailyBudget(val provider: String, val limit: Long) : FailureCode
    data object ProactiveBudget : FailureCode
    /** [detail] 是服务端原话(已去掉末尾句号),没有为空;[model] 不知道为空。 */
    data class ModelNotFound(val model: String, val detail: String) : FailureCode
    data class ModelNotAvailable(val model: String) : FailureCode
    data class ToolsUnsupported(val model: String) : FailureCode
    data object ContextTooLong : FailureCode
    data object ContentRefused : FailureCode
    data class ReasoningEffortRejected(val detail: String) : FailureCode
    data class ServiceTierRejected(val detail: String) : FailureCode
    data object ModelRateLimited : FailureCode
    data object Network : FailureCode
    data object ProxyUnreachable : FailureCode
    data object ProxyAuthFailed : FailureCode
    /** [detail] 已脱敏、去掉网页;没有可显示的原话为 null。 */
    data class Server(val status: Int, val detail: String?) : FailureCode
    data object StreamCut : FailureCode
    /** [detail] 是解析失败的说明原话,没有为空。 */
    data class BadResponse(val detail: String, val inStream: Boolean) : FailureCode
    data object ChatGptLimitReached : FailureCode
    data class ChatGptNotEligible(val detail: String) : FailureCode
    data class SignInExpired(val account: String) : FailureCode
    data class AccountPlanNotAllowed(val account: String, val detail: String) : FailureCode
    /** 整条备援链都失败:[primary] 是主模型的失败,[trail] 按尝试顺序记每个模型。 */
    data class ChainFailed(val primary: FailureCode, val trail: List<ChainLink>) : FailureCode
    data class GroupUnavailable(val group: String, val detail: String) : FailureCode
    data class GroupExhausted(val group: String, val detail: String) : FailureCode

    /** 运行记录里取消、异常中断的结束说明。 */
    data object Cancelled : FailureCode
    data object Aborted : FailureCode

    companion object {
        /** 模型错误对应的失败码。 */
        fun of(e: ModelError): FailureCode = when (e) {
            is ModelError.Auth -> ModelAuth
            is ModelError.IllegalHeader -> IllegalHeader
            is ModelError.QuotaExceeded -> QuotaExceeded
            is ModelError.TaskBudgetExceeded -> TaskBudget(e.limit)
            is ModelError.DailyBudgetExceeded -> DailyBudget(e.providerName, e.limit)
            is ModelError.ProactiveBudgetExceeded -> ProactiveBudget
            is ModelError.ModelNotFound -> ModelNotFound(e.model, if (e.detail.isEmpty()) "" else quoted(e.detail))
            is ModelError.ModelNotAvailable -> ModelNotAvailable(e.model)
            is ModelError.ToolsUnsupported -> ToolsUnsupported(e.model)
            is ModelError.ContextTooLong -> ContextTooLong
            is ModelError.ContentRefused -> ContentRefused
            is ModelError.ReasoningEffortRejected -> ReasoningEffortRejected(quoted(e.detail))
            is ModelError.ServiceTierRejected -> ServiceTierRejected(if (e.detail.isBlank()) "" else quoted(e.detail))
            is ModelError.RateLimited -> ModelRateLimited
            is ModelError.Network -> Network
            is ModelError.Proxy -> when (e.failure) {
                ProxyFailure.Unreachable -> ProxyUnreachable
                ProxyFailure.AuthFailed -> ProxyAuthFailed
            }
            is ModelError.Server -> Server(e.status, safeServerDetail(e.detail))
            is ModelError.StreamCut -> StreamCut
            is ModelError.BadResponse -> BadResponse(e.detail, e.inStream)
            is ModelError.ChatGptLimitReached -> ChatGptLimitReached
            is ModelError.ChatGptNotEligible -> ChatGptNotEligible(if (e.detail.isEmpty()) "" else quoted(e.detail))
            is ModelError.SignInExpired -> SignInExpired(e.account)
            is ModelError.AccountPlanNotAllowed -> AccountPlanNotAllowed(e.account, if (e.detail.isEmpty()) "" else quoted(e.detail))
            is ModelError.ChainFailed -> ChainFailed(of(e.primary), e.entries.map { (name, err) ->
                ChainLink(name, chainErrorTag(err), err.message.orEmpty().lineSequence().firstOrNull().orEmpty().take(80))
            })
            is ModelError.GroupUnavailable -> GroupUnavailable(e.group, e.detail)
            is ModelError.GroupExhausted -> GroupExhausted(e.group, e.detail)
        }
    }
}

/** 备援链里的一环:[tag] 是状态码或故障名(如「HTTP 429」「network」),[summary] 是这个错误的一行原话(诊断用)。 */
data class ChainLink(val name: String, val tag: String, val summary: String)

/** 守卫叫停的说明。 */
enum class GuardWhy { RepeatingAction, NoProgressUnresponsive, NoProgress, ReadLoop, TooManyFailures, SandboxLoop, Other }

/** 失败码 → 文字。界面启动时装上 [localized](按界面语言取资源);没装时用中文 [fallback]。 */
object FailureTexts {
    @Volatile var localized: ((FailureCode) -> String)? = null

    fun text(code: FailureCode): String = localized?.invoke(code) ?: fallback(code)

    /** 带码的失败结局,说明按当前语言给出。 */
    fun failed(code: FailureCode, kind: FailKind): TaskState.Failed = TaskState.Failed(text(code), kind, code)

    /** 没装界面翻译时的中文说法(命令行评测、单测按它认)。 */
    fun fallback(code: FailureCode): String = when (code) {
        is FailureCode.StepLimit -> "已达到 ${code.maxSteps} 步上限,任务没有完成。"
        FailureCode.CloseoutNoResult -> "任务进度已经完成,但模型没有给出结果。"
        is FailureCode.NoNewData -> "连续 ${code.limit} 次没有读到新数据,任务已停止。"
        FailureCode.NoAnswer -> "模型停止了操作,没有给出回答。"
        FailureCode.ToolCallAsText -> "模型的工具调用没有被服务端识别,原样作为文字返回了,没能执行。"
        is FailureCode.ModelException -> "模型调用异常:${code.detail}"
        is FailureCode.GuardStop -> "تم الإيقاف بأمان (${code.code}): ${guardWhy(code.why)}."
        FailureCode.ModelAuth -> "رفضت خدمة النموذج الطلب: مفتاح API غير صالح أو بدون صلاحية. تحقق من المفتاح في الإعدادات."
        FailureCode.IllegalHeader -> "يحتوي مفتاح API على رموز غير صالحة. الصق المفتاح فقط بدون مسافات أو سطور إضافية."
        FailureCode.QuotaExceeded -> "انتهى رصيد أو حصة حساب النموذج. تحقق من رصيدك لدى مزود الخدمة."
        is FailureCode.TaskBudget -> "تم الوصول إلى الحد الأقصى (${code.limit} Token) لهذه المهمة ولم تكتمل."
        is FailureCode.DailyBudget ->
            "وصل مزود الخدمة «${code.provider}» للحد اليومي (${code.limit} Token). سيتجدد تلقائياً غداً."
        FailureCode.ProactiveBudget -> "تم استهلاك الحد اليومي للمهام الاستباقية. سيتجدد تلقائياً غداً."
        is FailureCode.ModelNotFound -> {
            val check = "تحقق من اسم النموذج وعنوان الواجهة (Base URL) في الإعدادات › النماذج."
            when {
                code.detail.isNotEmpty() ->
                    (if (code.model.isEmpty()) "" else "عند استدعاء النموذج «${code.model}»: ") +
                        "رد الخادم: ${code.detail}. $check"
                code.model.isEmpty() -> "لم يتم العثور على النموذج. $check"
                else -> "النموذج «${code.model}» غير موجود لدى هذا المزود. $check"
            }
        }
        is FailureCode.ModelNotAvailable ->
            "النموذج «${code.model.ifEmpty { "الحالي" }}» غير متاح لهذا الحساب أو بدون صلاحية. غيّر النموذج من الإعدادات › النماذج."
        is FailureCode.ToolsUnsupported ->
            "النموذج «${code.model.ifEmpty { "الحالي" }}» لا يدعم استدعاء الأدوات. يرجى اختيار نموذج يدعم الأدوات."
        FailureCode.ContextTooLong -> "تجاوز طول المحادثة الحد الأقصى للنموذج. اختر نموذجاً بسياق أكبر أو ابدأ محادثة جديدة."
        FailureCode.ContentRefused -> "رفض النموذج معالجة هذا المحتوى. عدّل الطلب أو جرّب نموذجاً آخر."
        is FailureCode.ReasoningEffortRejected ->
            "النموذج لا يقبل مستوى التفكير المحدد. رد الخادم: ${code.detail}. غيّر مستوى التفكير من الإعدادات."
        is FailureCode.ServiceTierRejected ->
            "مزود الخدمة لا يقبل مستوى السرعة المحدد." +
                (if (code.detail.isEmpty()) "" else " رد الخادم: ${code.detail}.")
        FailureCode.ModelRateLimited -> "الطلبات كثيرة جداً على خدمة النموذج. يرجى المحاولة لاحقاً أو التحقق من حدود حسابك."
        FailureCode.Network -> "فشل الاتصال بخدمة النموذج بعد إعادة المحاولة. تحقق من الشبكة وعنوان الواجهة."
        FailureCode.ProxyUnreachable ->
            "تعذر الاتصال بالبروكسي. تحقق من إعدادات البروكسي في الإعدادات › الشبكة."
        FailureCode.ProxyAuthFailed -> "رفض البروكسي اسم المستخدم أو كلمة المرور (HTTP 407)."
        is FailureCode.Server ->
            if (code.detail != null) "خطأ في خادم النموذج (HTTP ${code.status}: ${code.detail})، يرجى المحاولة لاحقاً."
            else "خطأ في خادم النموذج (HTTP ${code.status})، يرجى المحاولة لاحقاً."
        FailureCode.StreamCut ->
            "انقطع الاتصال قبل اكتمال رد النموذج. غالباً بسبب ضعف الشبكة، يرجى المحاولة مجدداً."
        is FailureCode.BadResponse -> {
            val head = if (code.detail.isEmpty()) "أرجع النموذج استجابة غير قابلة للقراءة" else "استجابة غير صالحة من النموذج: ${code.detail}"
            if (code.inStream) "$head. انقطعت الاستجابة أثناء البث، يرجى المحاولة مجدداً."
            else "$head. تحقق من عنوان الواجهة ونوع البروتوكول."
        }
        FailureCode.ChatGptLimitReached ->
            "انتهت حصة ChatGPT المتاحة مؤقتاً. حاول لاحقاً أو اختر نموذجاً آخر."
        is FailureCode.ChatGptNotEligible ->
            "هذا الحساب غير مؤهل لاستخدام حصة ChatGPT في التطبيقات الأخرى.${if (code.detail.isEmpty()) "" else " (${code.detail})"}"
        is FailureCode.SignInExpired -> "انتهت جلسة تسجيل الدخول في ${code.account}، يرجى إعادة تسجيل الدخول من الإعدادات."
        is FailureCode.AccountPlanNotAllowed ->
            "باقة اشتراكك في ${code.account} لا تدعم هذه الواجهة (HTTP 403).${if (code.detail.isEmpty()) "" else " (${code.detail})"}"
        is FailureCode.ChainFailed -> {
            val trail = code.trail.joinToString("؛ ") { "«${it.name}»${it.tag}: ${it.summary}" }
            fallback(code.primary) + " فشلت جميع النماذج الاحتياطية: $trail."
        }
        is FailureCode.GroupUnavailable ->
            "لا توجد نماذج متاحة في المجموعة «${code.group}»${if (code.detail.isEmpty()) "" else " (${code.detail})"}."
        is FailureCode.GroupExhausted ->
            "وصلت جميع نماذج المجموعة «${code.group}» للحد الأقصى${if (code.detail.isEmpty()) "" else " (${code.detail})"}."
        FailureCode.Cancelled -> "تم الإلغاء"
        FailureCode.Aborted -> "توقفت المهمة بشكل غير متوقع"
    }

    private fun guardWhy(why: GuardWhy): String = when (why) {
        GuardWhy.RepeatingAction -> "تكرار نفس الإجراء دون نتيجة"
        GuardWhy.NoProgressUnresponsive -> "تعذر قراءة عناصر الشاشة أو عدم استجابة التطبيق لأوامر تيقن AI"
        GuardWhy.NoProgress -> "لم تتغير الشاشة بعد عدة محاولات"
        GuardWhy.ReadLoop -> "تكررت قراءة نفس الصفحة دون تغيير"
        GuardWhy.TooManyFailures -> "فشل متكرر في تنفيذ الخطوات"
        GuardWhy.SandboxLoop -> "فشل متكرر لنفس الأمر"
        GuardWhy.Other -> "تم تفعيل حماية الإيقاف التلقائي"
    }
}

/** 链失败记录里每个错误的短标签:认得出的写 HTTP 状态码,其余写故障名。 */
private fun chainErrorTag(e: ModelError): String = when (e) {
    is ModelError.Server -> " HTTP ${e.status}"
    is ModelError.RateLimited -> " HTTP 429"
    else -> " ${RetryPolicy.label(e)}"
}

private fun safeServerDetail(raw: String?): String? {
    val trimmed = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    if (trimmed.startsWith("<!", ignoreCase = true) ||
        trimmed.startsWith("<html", ignoreCase = true) ||
        trimmed.startsWith("<head", ignoreCase = true) ||
        trimmed.startsWith("<body", ignoreCase = true)
    ) return null
    val normalized = trimmed.replace(Regex("""\s+"""), " ")
    val masked = sa.tiqandv.tiqan.core.run.record.Redactor.text(normalized).trim()
    return masked.takeIf { it.isNotEmpty() }?.let(::quoted)
}

/** 引在句中的服务端原话:去掉末尾一个句号(原话自带的),由引它的句子补上自己的句号;省略号(截短的「…」、「...」)不动。 */
private fun quoted(detail: String): String =
    when {
        detail.endsWith("..") -> detail
        detail.endsWith(".") || detail.endsWith("。") -> detail.dropLast(1)
        else -> detail
    }
