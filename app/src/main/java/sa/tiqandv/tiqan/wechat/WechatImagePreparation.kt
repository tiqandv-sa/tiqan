package sa.tiqandv.tiqan.wechat

import sa.tiqandv.tiqan.channel.PreparedInboundImage
import sa.tiqandv.tiqan.channel.prepareInboundImage
import sa.tiqandv.tiqan.core.cap.wechat.WechatDownloadedImage

internal fun prepareWechatImage(image: WechatDownloadedImage): PreparedWechatImage =
    prepareInboundImage(image.bytes, image.extension)
