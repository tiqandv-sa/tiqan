package sa.tiqandv.tiqan.settings.ui.models

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import sa.tiqandv.tiqan.settings.LiteRtLmStore
import sa.tiqandv.tiqan.ui.components.GroupCard
import sa.tiqandv.tiqan.ui.components.GroupLabel
import sa.tiqandv.tiqan.ui.theme.MikaTheme
import sa.tiqandv.tiqan.ui.theme.MikaType

private data class LiteRtDownloadState(
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = 1L,
    val error: String? = null,
)

@Composable
internal fun LiteRtLmCatalogSection(
    selectedModel: String,
    onSelectModel: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val c = MikaTheme.colors
    var refreshTick by remember { mutableIntStateOf(0) }
    val downloads = remember { mutableStateMapOf<String, LiteRtDownloadState>() }
    val jobs = remember { mutableStateMapOf<String, Job>() }

    GroupLabel("نماذج LiteRT-LM المحلية (بدون إنترنت)")
    GroupCard {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            LiteRtLmStore.catalog.forEach { entry ->
                val installed = remember(refreshTick, entry.id) {
                    LiteRtLmStore.resolveModelFile(context, entry.id) != null
                }
                val dl = downloads[entry.id]
                val isDownloading = jobs[entry.id]?.isActive == true
                val isSelected = selectedModel.trim() == entry.id

                Column(Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                "${entry.title} (${entry.sizeMb} MB)",
                                style = MikaType.Body,
                                color = if (isSelected) c.accent else c.ink,
                            )
                            Text(entry.subtitle, style = MikaType.Hint, color = c.ink2)
                        }
                        when {
                            isDownloading -> {
                                TextButton(onClick = {
                                    jobs.remove(entry.id)?.cancel()
                                    downloads.remove(entry.id)
                                }) {
                                    Text("إلغاء", color = c.warn)
                                }
                            }
                            installed -> {
                                Row {
                                    TextButton(onClick = { onSelectModel(entry.id) }) {
                                        Text(if (isSelected) "مختار ✓" else "اختيار")
                                    }
                                    TextButton(onClick = {
                                        LiteRtLmStore.deleteModel(context, entry.id)
                                        refreshTick++
                                    }) {
                                        Text("حذف", color = c.warn)
                                    }
                                }
                            }
                            else -> {
                                TextButton(onClick = {
                                    downloads[entry.id] = LiteRtDownloadState(0L, entry.sizeMb.toLong() * 1024L * 1024L)
                                    jobs[entry.id] = scope.launch {
                                        try {
                                            LiteRtLmStore.downloadModel(context, entry) { done, total ->
                                                downloads[entry.id] = LiteRtDownloadState(done, total.coerceAtLeast(1L))
                                            }
                                            downloads.remove(entry.id)
                                            jobs.remove(entry.id)
                                            refreshTick++
                                            onSelectModel(entry.id)
                                        } catch (_: CancellationException) {
                                            downloads.remove(entry.id)
                                        } catch (t: Throwable) {
                                            downloads[entry.id] = LiteRtDownloadState(
                                                error = t.message ?: "فشل التحميل",
                                            )
                                            jobs.remove(entry.id)
                                        }
                                    }
                                }) {
                                    Text("تنزيل")
                                }
                            }
                        }
                    }

                    if (dl != null) {
                        Spacer(Modifier.height(4.dp))
                        if (dl.error != null) {
                            Text("خطأ: ${dl.error}", style = MikaType.Hint, color = c.warn)
                        } else {
                            val ratio = (dl.downloadedBytes.toFloat() / dl.totalBytes.toFloat()).coerceIn(0f, 1f)
                            val doneMb = dl.downloadedBytes / (1024 * 1024)
                            val totalMb = dl.totalBytes / (1024 * 1024)
                            LinearProgressIndicator(
                                progress = { ratio },
                                modifier = Modifier.fillMaxWidth().height(6.dp),
                            )
                            Text(
                                "$doneMb / $totalMb MB (${(ratio * 100).toInt()}%)",
                                style = MikaType.Hint,
                                color = c.ink2,
                            )
                        }
                    }
                }
            }
        }
    }
}
