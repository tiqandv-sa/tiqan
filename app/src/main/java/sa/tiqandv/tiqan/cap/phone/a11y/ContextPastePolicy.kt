package sa.tiqandv.tiqan.cap.phone.a11y

import sa.tiqandv.tiqan.core.screen.uistate.UnseenField

internal object ContextPastePolicy {
    fun canProbe(enabled: Boolean, password: Boolean, inList: Boolean, role: String): Boolean =
        enabled && !password && !inList && !role.endsWith("Button")

    fun canRetry(reason: String): Boolean = reason == "input_not_sent" || reason == UnseenField.POINT_NOT_TYPED
}
