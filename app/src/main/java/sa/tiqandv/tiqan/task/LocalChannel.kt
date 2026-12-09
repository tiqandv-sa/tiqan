package sa.tiqandv.tiqan.task

import sa.tiqandv.tiqan.core.run.Channel
import sa.tiqandv.tiqan.core.run.ChannelInput
import sa.tiqandv.tiqan.core.run.ChannelInputSink
import sa.tiqandv.tiqan.core.run.ChannelPeer
import sa.tiqandv.tiqan.core.run.Delivery
import sa.tiqandv.tiqan.core.run.SendOutcome

/** 手机上的任务卡片和通知：任务服务仍绘制现有界面，此适配器承接送达账本。 */
class LocalChannel(private val deliverLocal: suspend (ChannelPeer, Delivery) -> SendOutcome) : Channel {
    override val id = ID
    override val confirms = true
    private var sink: ChannelInputSink? = null

    override fun start(sink: ChannelInputSink): AutoCloseable {
        this.sink = sink
        return AutoCloseable { if (this.sink === sink) this.sink = null }
    }

    override suspend fun send(peer: ChannelPeer, delivery: Delivery): SendOutcome =
        if (delivery is Delivery.Image) SendOutcome.Failed else deliverLocal(peer, delivery)
    suspend fun receive(input: ChannelInput) { sink?.receive(input) }

    companion object { const val ID = "local" }
}
