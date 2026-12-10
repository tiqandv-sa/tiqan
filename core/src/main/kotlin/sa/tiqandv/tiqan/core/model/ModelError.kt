package sa.tiqandv.tiqan.core.model

import sa.tiqandv.tiqan.core.net.ProxyFailure

sealed class ModelError(message: String, cause: Throwable? = null) : Exception(message, cause) {
    class Auth : ModelError("مفتاح API غير صالح أو بدون صلاحية")
    class IllegalHeader(val header: String) : ModelError("يحتوي مفتاح API على رموز غير صالحة")
    class QuotaExceeded : ModelError("انتهى رصيد أو حصة الحساب")
    class TaskBudgetExceeded(val limit: Long, val used: Long) : ModelError("تم الوصول إلى الحد الأقصى لرموز (Tokens) هذه المهمة")
    class DailyBudgetExceeded(
        val providerName: String, val limit: Long, val used: Long, val providerId: String? = null,
    ) : ModelError("تم استهلاك الحد اليومي لمزود الخدمة")
    class ProactiveBudgetExceeded(val limit: Long, val used: Long, val byCalls: Boolean = false) : ModelError("تم استهلاك الحد اليومي للمهام الاستباقية")
    class RateLimited(val retryAfterMs: Long?) : ModelError("الطلبات كثيرة جداً، يرجى المحاولة لاحقاً")
    class ContextTooLong : ModelError("طول المحادثة تجاوز الحد الأقصى للنموذج")
    class ModelNotFound(val model: String = "", val detail: String = "") :
        ModelError(if (model.isEmpty()) "لم يتم العثور على النموذج" else "لم يتم العثور على النموذج «$model»")
    class ModelNotAvailable(val model: String = "", val detail: String = "", val status: Int = 0) :
        ModelError(if (model.isEmpty()) "هذا الحساب لا يملك صلاحية استخدام النموذج" else "هذا الحساب لا يملك صلاحية استخدام النموذج «$model»")
    class ToolsUnsupported(val model: String = "") :
        ModelError(if (model.isEmpty()) "هذا النموذج لا يدعم استدعاء الأدوات" else "النموذج «$model» لا يدعم استدعاء الأدوات")
    class Network(cause: Throwable? = null) : ModelError("فشل الاتصال بالشبكة", cause)
    class Proxy(val failure: ProxyFailure, cause: Throwable? = null) : ModelError(
        when (failure) {
            ProxyFailure.Unreachable -> "تعذر الاتصال بالبروكسي"
            ProxyFailure.AuthFailed -> "رفض البروكسي اسم المستخدم أو كلمة المرور"
        },
        cause,
    )
    class StreamCut : ModelError("انقطع الاتصال قبل اكتمال الرد")
    class Server(val status: Int, val detail: String? = null) : ModelError(
        "خطأ في خادم النموذج (HTTP $status)" + (detail?.takeIf { it.isNotBlank() }?.let { ": " + it.take(200) } ?: ""),
    )
    class ContentRefused : ModelError("رفض النموذج معالجة هذا المحتوى")
    class ReasoningEffortRejected(val detail: String) : ModelError("النموذج لا يقبل مستوى التفكير المحدد")
    class ServiceTierRejected(val detail: String) : ModelError("مزود الخدمة لا يقبل مستوى السرعة المحدد")
    class ChatGptLimitReached : ModelError("انتهت حصة ChatGPT المتاحة مؤقتاً")
    class ChatGptNotEligible(val detail: String = "") :
        ModelError(if (detail.isEmpty()) "هذا الحساب غير مؤهل لاستخدام حصة ChatGPT في تطبيقات أخرى" else "هذا الحساب غير مؤهل لاستخدام حصة ChatGPT: $detail")
    class SignInExpired(val account: String = "ChatGPT") : ModelError("انتهت جلسة تسجيل الدخول، يرجى تسجيل الدخول مجدداً")
    class AccountPlanNotAllowed(val account: String, val detail: String = "") :
        ModelError("باقة اشتراكك في $account لا تدعم هذه الواجهة")
    class BadResponse(val detail: String = "", cause: Throwable? = null, val inStream: Boolean = false) :
        ModelError(if (detail.isEmpty()) "أرجع النموذج استجابة غير قابلة للقراءة" else "استجابة غير صالحة من النموذج: $detail", cause) {
        fun inStream(): BadResponse = if (inStream) this else BadResponse(detail, cause, inStream = true)
    }
    class ChainFailed(val primary: ModelError, val entries: List<Pair<String, ModelError>>) :
        ModelError(primary.message.orEmpty())

    class GroupUnavailable(val group: String = "", val detail: String = "") :
        ModelError(if (detail.isEmpty()) "لا توجد نماذج متاحة في المجموعة «$group»" else "لا توجد نماذج متاحة في المجموعة «$group»: $detail")

    class GroupExhausted(val group: String = "", val detail: String = "") :
        ModelError(if (detail.isEmpty()) "وصلت جميع نماذج المجموعة «$group» للحد الأقصى" else "وصلت جميع نماذج المجموعة «$group» للحد الأقصى: $detail")
}

/** 错误分类的共用判断:哪些错误是一时的,过一会儿再发同一个请求可能就好。 */
object ModelErrors {
    fun transient(e: Throwable): Boolean = when (e) {
        is ModelError.RateLimited, is ModelError.Network -> true
        is ModelError.StreamCut, is ModelError.BadResponse -> streamFault(e)
        is ModelError.Server -> e.status in 500..599
        is ModelError.Proxy -> e.failure == ProxyFailure.Unreachable
        else -> false
    }

    /**
     * 这一次流式回复本身坏了:途中断开([ModelError.StreamCut]),或途中收到读不懂的内容([ModelError.BadResponse.inStream])。
     * 重试、换备援、熔断都把这两种当同一类。
     */
    fun streamFault(e: Throwable): Boolean = e is ModelError.StreamCut || (e is ModelError.BadResponse && e.inStream)
}
