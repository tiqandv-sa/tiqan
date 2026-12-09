package sa.tiqandv.tiqan.wechat

import sa.tiqandv.tiqan.settings.ChatGptSignInService
import org.junit.Assert.assertEquals
import org.junit.Test

class WechatNotificationIdTest {
    /** 同一编号的通知后发的顶掉先发的:能同时开着的前台服务各用各的编号。 */
    @Test fun foregroundServicesUseTheirOwnIds() {
        val ids = mapOf(
            "WechatService" to WechatService.NOTIFICATION_ID,
            "ChatGptSignInService" to ChatGptSignInService.NOTIFICATION_ID,
            "TelegramService" to sa.tiqandv.tiqan.telegram.TelegramService.NOTIFICATION_ID,
            "DiscordService" to sa.tiqandv.tiqan.discord.DiscordService.NOTIFICATION_ID,
            "SlackService" to sa.tiqandv.tiqan.slack.SlackService.NOTIFICATION_ID,
        )
        assertEquals(ids.toString(), ids.size, ids.values.toSet().size)
    }
}
