package sa.tiqandv.tiqan.voice.ondevice

import sa.tiqandv.tiqan.i18n.AppLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import sa.tiqandv.tiqan.voice.model.FakeVoiceOwnedAccountSource
import sa.tiqandv.tiqan.voice.model.FakeVoiceProviderAccountSource
import sa.tiqandv.tiqan.voice.model.MemoryVoiceCatalogBackend
import sa.tiqandv.tiqan.voice.model.VoiceAccountResolver
import sa.tiqandv.tiqan.voice.model.VoiceAdapterRegistry
import sa.tiqandv.tiqan.voice.model.VoiceCatalogStore
import sa.tiqandv.tiqan.voice.model.VoiceModelEnvironment
import sa.tiqandv.tiqan.voice.model.adapters.FakeOnDeviceBackend
import sa.tiqandv.tiqan.voice.model.adapters.installTestPack
import sa.tiqandv.tiqan.voice.model.adapters.testPackEntry

class OnDeviceAutoTest {
    @get:Rule val tmp = TemporaryFolder()

    private fun entry(id: String, recommendedFor: List<String>) = VoicePackEntry(
        id = id, version = 1, backend = "fake", family = "f", displayName = id,
        languages = listOf("zh", "en"), recommendedFor = recommendedFor,
        files = listOf(VoicePackFile("m.onnx", "model", 3, "00".repeat(32))),
        license = VoicePackLicense("MIT", "LICENSE", "test"), upstream = "https://example.invalid/",
    )

    private val catalog = VoicePackCatalog(
        "https://example.invalid/",
        listOf(entry("sense", listOf("zh-Hans", "en")), entry("whisper", listOf("tr")), entry("dolphin", listOf("vi"))),
    )

    private fun installed(vararg ids: String): (VoicePackEntry) -> Boolean = { it.id in ids }

    @Test fun autoUsesRecommendedPack() {
        // 两个都装了:按识别语言推荐的那个优先,不按清单顺序
        assertEquals("whisper", OnDeviceAuto.pick("tr-TR", AppLanguage.English, catalog, installed("sense", "whisper"))?.id)
        assertEquals("dolphin", OnDeviceAuto.pick("vi-VN", AppLanguage.English, catalog, installed("sense", "dolphin"))?.id)
    }

    @Test fun recommendationFollowsAppLanguageWhenNoSpeechTag() {
        assertEquals("whisper", OnDeviceAuto.pick(null, AppLanguage.Turkish, catalog, installed("sense", "whisper"))?.id)
    }

    @Test fun autoFallsBackToAnyPack() {
        // 推荐的(sense)没装:用清单里第一个装了的
        assertEquals("whisper", OnDeviceAuto.pick("zh-CN", AppLanguage.SimplifiedChinese, catalog, installed("dolphin", "whisper"))?.id)
    }

    @Test fun nothingInstalledPicksNothing() {
        assertNull(OnDeviceAuto.pick("zh-CN", AppLanguage.SimplifiedChinese, catalog, installed()))
    }

    @Test fun installedPackNeedsFilesSupportedDeviceAndRegistration() {
        val root = tmp.newFolder("voice-models")
        val pack = testPackEntry("sense")
        val voiceCatalog = VoiceCatalogStore(MemoryVoiceCatalogBackend(), migrated = true)
        fun env(abi: Boolean) = VoiceModelEnvironment(
            catalog = voiceCatalog,
            accountResolver = VoiceAccountResolver(FakeVoiceProviderAccountSource(), FakeVoiceOwnedAccountSource()),
            registry = VoiceAdapterRegistry(),
            credentials = FakeVoiceOwnedAccountSource(),
            voicePacks = VoicePackStore(root) { Long.MAX_VALUE },
            voicePackCatalog = { VoicePackCatalog("https://example.invalid/", listOf(pack)) },
            voicePackBackends = OnDeviceBackends(listOf(FakeOnDeviceBackend(abi = abi))),
        )

        voiceCatalog.installVoicePack(pack)
        assertNull("files missing", OnDeviceAuto.installedPack(env(abi = true), "zh-CN"))
        installTestPack(root, pack)
        assertEquals("sense", OnDeviceAuto.installedPack(env(abi = true), "zh-CN"))
        assertNull("device cannot run it", OnDeviceAuto.installedPack(env(abi = false), "zh-CN"))
        voiceCatalog.removeVoicePack("sense")
        assertNull("not registered in the voice catalog", OnDeviceAuto.installedPack(env(abi = true), "zh-CN"))
    }

    @Test fun environmentWithoutPacksPicksNothing() {
        val env = VoiceModelEnvironment(
            catalog = VoiceCatalogStore(MemoryVoiceCatalogBackend(), migrated = true),
            accountResolver = VoiceAccountResolver(FakeVoiceProviderAccountSource(), FakeVoiceOwnedAccountSource()),
            registry = VoiceAdapterRegistry(),
            credentials = FakeVoiceOwnedAccountSource(),
        )
        assertNull(OnDeviceAuto.installedPack(env, "zh-CN"))
    }
}
