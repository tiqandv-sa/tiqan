package sa.tiqandv.tiqan.skills.ui

import sa.tiqandv.tiqan.R
import sa.tiqandv.tiqan.i18n.tr
import androidx.compose.ui.res.stringResource
import android.content.Intent
import androidx.compose.ui.platform.LocalContext
import sa.tiqandv.tiqan.ui.components.keepsKeyboard
import sa.tiqandv.tiqan.ui.components.KeyboardDismissArea
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import sa.tiqandv.tiqan.ui.components.MikaDialog
import sa.tiqandv.tiqan.ui.components.MikaTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import sa.tiqandv.tiqan.core.learn.knowledge.AppKnowledgeStage
import sa.tiqandv.tiqan.core.learn.knowledge.FrontMatter
import sa.tiqandv.tiqan.core.learn.skills.SkillImport
import sa.tiqandv.tiqan.core.learn.skills.SkillMeta
import sa.tiqandv.tiqan.chat.AttachFilesProvider
import sa.tiqandv.tiqan.skills.SkillImportFlow
import androidx.compose.runtime.rememberCoroutineScope
import androidx.core.content.FileProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import sa.tiqandv.tiqan.ui.components.ActionSheet
import sa.tiqandv.tiqan.ui.components.ButtonKind
import sa.tiqandv.tiqan.ui.components.ButtonSize
import sa.tiqandv.tiqan.ui.components.EmptyNote
import sa.tiqandv.tiqan.ui.components.GroupCard
import sa.tiqandv.tiqan.ui.components.GroupLabel
import sa.tiqandv.tiqan.ui.components.ListRow
import sa.tiqandv.tiqan.ui.components.MikaButton
import sa.tiqandv.tiqan.ui.components.MikaSwitch
import sa.tiqandv.tiqan.ui.components.RowActions
import sa.tiqandv.tiqan.ui.components.RowChevron
import sa.tiqandv.tiqan.ui.components.SheetAction
import sa.tiqandv.tiqan.ui.theme.MikaTheme
import sa.tiqandv.tiqan.ui.theme.MikaType
import sa.tiqandv.tiqan.memory.ui.AppKnowledgeRow
import sa.tiqandv.tiqan.memory.ui.MemoryViewModel
import sa.tiqandv.tiqan.memory.ui.SkillRow
import sa.tiqandv.tiqan.memory.ui.SkillsUi

/**
 * 技能相关的两块内容。[pending] 为假是「技能」段:已收下的个人技能(开关即启用/停用)和在用的 App 知识;
 * 为真是「待确认」段里的部分:新技能草稿(看全文、改一改再收下、收下、不要)和 App 知识草稿。
 * 个人技能可以分享全文出去,别人分享来的全文从「导入技能」粘进来,先进「待确认」(#165)。
 */
@Composable
internal fun SkillsSection(vm: MemoryViewModel, ui: SkillsUi, pending: Boolean, onMarket: () -> Unit = {}, onImport: (() -> Unit)? = null) {
    var viewing by remember { mutableStateOf<String?>(null) }
    var editing by remember { mutableStateOf<SkillRow?>(null) }
    var acting by remember { mutableStateOf<SkillRow?>(null) }
    var editingSkill by remember { mutableStateOf<SkillRow?>(null) }
    var importing by remember { mutableStateOf(false) }
    var repoDownloadOpen by remember { mutableStateOf(false) }
    var updating by remember { mutableStateOf<SkillRow?>(null) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    fun toggle(id: String) { viewing = if (viewing == id) null else id }

    if (pending) {
        if (ui.drafts.isNotEmpty()) {
            GroupLabel(stringResource(R.string.skills_drafts))
            GroupCard {
                ui.drafts.forEachIndexed { i, d ->
                    Column(Modifier.testTag("skill-row")) {
                        ListRow(null, d.display, d.description.ifBlank { null }, first = i == 0,
                            detail = stringResource(R.string.skills_imported).takeIf { d.imported }, onClick = { toggle(d.id) })
                        SkillBody(d, expanded = viewing == d.id)
                        RowActions {
                            MikaButton(stringResource(R.string.skills_accept_try), { vm.approveSkill(d.id) }, size = ButtonSize.Small)
                            MikaButton(stringResource(R.string.edit_it), { editing = d }, kind = ButtonKind.Tonal, size = ButtonSize.Small)
                            MikaButton(if (viewing == d.id) stringResource(R.string.skills_hide_full) else stringResource(R.string.skills_view_full), { toggle(d.id) }, kind = ButtonKind.Tonal, size = ButtonSize.Small)
                            MikaButton(stringResource(R.string.no_thanks), { vm.rejectSkill(d.id) }, kind = ButtonKind.Tonal, size = ButtonSize.Small)
                        }
                    }
                }
            }
        }
        val drafts = ui.appKnowledge.filter { it.stage == AppKnowledgeStage.Draft }
        if (drafts.isNotEmpty()) {
            GroupLabel(stringResource(R.string.skills_app_drafts))
            GroupCard {
                drafts.forEachIndexed { i, row -> AppKnowledgeItem(vm, row, i == 0, viewing == row.id) { toggle(row.id) } }
            }
        }
    } else {
        GroupLabel(stringResource(R.string.skills_mine))
        GroupCard {
            if (ui.installed.isEmpty()) EmptyNote(stringResource(R.string.skills_empty))
            ui.installed.forEachIndexed { i, s ->
                val state = when { s.suspended -> stringResource(R.string.skills_suspended); s.trial -> stringResource(R.string.skills_trial); else -> null }
                val detail = listOfNotNull(stringResource(R.string.skills_user_created).takeIf { s.userCreated },
                    s.origin?.let { stringResource(R.string.skill_import_from, it) } ?: stringResource(R.string.skills_imported).takeIf { s.imported },
                    stringResource(R.string.skill_import_edited).takeIf { s.edited }, state, s.recent.takeIf { it.isNotEmpty() }?.let { stringResource(R.string.skills_recent, it.joinToString(" · ")) }).joinToString(" · ")
                Column(Modifier.testTag("skill-row")) {
                    ListRow(null, s.display, s.description.ifBlank { null }, first = i == 0, detail = detail, onClick = { acting = s }) {
                        MikaSwitch(!s.suspended, { on -> if (on) vm.restoreSkill(s.name) else vm.suspendSkill(s.name) })
                    }
                    SkillBody(s, expanded = viewing == s.id)
                }
            }
        }
        GroupLabel(stringResource(R.string.skills_get))
        GroupCard {
            ListRow(null, stringResource(R.string.skills_import), first = true, onClick = { onImport?.invoke() ?: run { importing = true } }) {
                RowChevron()
            }
            ListRow(null, stringResource(R.string.market_title), onClick = onMarket) {
                RowChevron()
            }
            ListRow(null, "تنزيل حسب التحديد (من المستودع)", onClick = { repoDownloadOpen = true }) {
                RowChevron()
            }
        }
        val inUse = ui.appKnowledge.filter { it.stage != AppKnowledgeStage.Draft }
        if (inUse.isNotEmpty()) {
            GroupLabel(stringResource(R.string.skills_app_knowledge))
            GroupCard {
                inUse.forEachIndexed { i, row -> AppKnowledgeItem(vm, row, i == 0, viewing == row.id) { toggle(row.id) } }
            }
        }
    }

    acting?.let { s ->
        ActionSheet(
            s.display,
            listOfNotNull(
                SheetAction(if (viewing == s.id) stringResource(R.string.skills_hide_full) else stringResource(R.string.skills_view_full)) { toggle(s.id) },
                SheetAction(stringResource(R.string.skills_edit_full)) { editingSkill = s },
                // 原样导入的技能带着附件,只分享成 zip;Mika 自己的技能两种都行
                if (!s.standard) SheetAction(stringResource(R.string.skills_share)) {
                    val send = Intent(Intent.ACTION_SEND).setType("text/plain")
                        .putExtra(Intent.EXTRA_SUBJECT, s.display).putExtra(Intent.EXTRA_TEXT, SkillImport.shareable(s.markdown))
                    context.startActivity(Intent.createChooser(send, null))
                } else null,
                SheetAction(stringResource(R.string.skill_share_zip)) {
                    val flow = vm.importFlow
                    val skill = vm.skill(s.name)
                    if (flow != null && skill != null) scope.launch {
                        val file = withContext(Dispatchers.IO) {
                            File(context.cacheDir, "skill-share").apply { deleteRecursively(); mkdirs() }
                                .let { File(it, "${s.name}.zip") }.apply { writeBytes(flow.exportZip(skill)) }
                        }
                        val uri = FileProvider.getUriForFile(context, AttachFilesProvider.authority(context.packageName), file)
                        val send = Intent(Intent.ACTION_SEND).setType("application/zip").putExtra(Intent.EXTRA_STREAM, uri)
                            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        context.startActivity(Intent.createChooser(send, null))
                    }
                },
                if (s.canUpdate) SheetAction(stringResource(R.string.skill_check_update)) { updating = s } else null,
                if (s.canRestore) SheetAction(stringResource(R.string.skills_restore_prev)) { vm.restorePreviousSkill(s.name) } else null,
                SheetAction(stringResource(R.string.confirm_delete), destructive = true) { vm.deleteSkill(s.name) },
            ),
            onDismiss = { acting = null },
        )
    }

    updating?.let { s -> UpdateDialog(vm, s) { updating = null } }

    if (repoDownloadOpen) {
        RepoSkillsDownloadDialog(
            vm = vm,
            onDismiss = { repoDownloadOpen = false },
        )
    }

    if (importing) {
        var text by remember { mutableStateOf("") }
        var problem by remember { mutableStateOf<String?>(null) }
        MikaDialog(
            onDismissRequest = { importing = false },
            title = { Text(stringResource(R.string.skills_import)) },
            text = {
                KeyboardDismissArea {
                    Column {
                        Text(stringResource(R.string.skills_import_hint), style = MikaType.Hint, color = MikaTheme.colors.ink3)
                        MikaTextField(text, { text = it; problem = null }, Modifier.fillMaxWidth().padding(top = 8.dp).heightIn(min = 240.dp).keepsKeyboard().testTag("skill-import"))
                        problem?.let { Text(it, Modifier.padding(top = 6.dp), style = MikaType.Hint, color = MikaTheme.colors.bad) }
                    }
                }
            },
            confirmButton = {
                TextButton({ problem = vm.importSkill(text); if (problem == null) importing = false }, enabled = text.isNotBlank()) {
                    Text(stringResource(R.string.skills_import_confirm))
                }
            },
            dismissButton = { TextButton({ importing = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }

    editingSkill?.let { sk ->
        var text by remember(sk.name) { mutableStateOf(sk.markdown) }
        var problem by remember(sk.name) { mutableStateOf<String?>(null) }
        MikaDialog(
            onDismissRequest = { editingSkill = null },
            title = { Text(stringResource(R.string.skills_edit_full)) },
            text = {
                KeyboardDismissArea {
                    Column {
                        MikaTextField(text, { text = it; problem = null }, Modifier.fillMaxWidth().heightIn(min = 240.dp).keepsKeyboard().testTag("skill-edit-full"))
                        problem?.let { Text(it, Modifier.padding(top = 6.dp), style = MikaType.Hint, color = MikaTheme.colors.bad) }
                    }
                }
            },
            confirmButton = {
                TextButton({ problem = vm.editSkill(sk.name, text); if (problem == null) editingSkill = null }, enabled = text.isNotBlank()) {
                    Text(stringResource(R.string.save))
                }
            },
            dismissButton = { TextButton({ editingSkill = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }

    editing?.let { d ->
        var text by remember(d.id) { mutableStateOf(d.markdown) }
        MikaDialog(
            onDismissRequest = { editing = null },
            title = { Text(stringResource(R.string.skills_edit_title)) },
            text = { KeyboardDismissArea { MikaTextField(text, { text = it }, Modifier.fillMaxWidth().heightIn(min = 240.dp).keepsKeyboard().testTag("skill-markdown")) } },
            confirmButton = { TextButton({ vm.approveSkill(d.id, text); editing = null }) { Text(stringResource(R.string.skills_accept_try)) } },
            dismissButton = { TextButton({ editing = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

/** 一条 App 知识:点开看全文;草稿可收下试用,没核实的可归档;被试用中的修订暂时顶替的那份只看不动。 */
@Composable
private fun AppKnowledgeItem(vm: MemoryViewModel, row: AppKnowledgeRow, first: Boolean, expanded: Boolean, onToggle: () -> Unit) {
    val stage = if (row.replaced) tr(R.string.skills_app_replaced) else when (row.stage) {
        AppKnowledgeStage.Draft -> tr(if (row.revision) R.string.skills_app_revision else R.string.skills_app_addition)
        AppKnowledgeStage.Trial -> stringResource(R.string.skills_trial)
        AppKnowledgeStage.Verified -> tr(R.string.skills_verified)
        AppKnowledgeStage.Archived -> tr(R.string.skills_archived)
    }
    Column {
        ListRow(null, row.name, stage, first = first, onClick = onToggle)
        ChangesAndText(row.changedLines, expanded) {
            Text(row.markdown, Modifier.padding(top = 6.dp), style = MikaType.Hint, color = MikaTheme.colors.ink2)
        }
        RowActions {
            MikaButton(if (expanded) stringResource(R.string.skills_hide_full) else stringResource(R.string.skills_view_full), onToggle, kind = ButtonKind.Tonal, size = ButtonSize.Small)
            if (row.stage == AppKnowledgeStage.Draft) MikaButton(stringResource(R.string.skills_accept_try), { vm.approveAppDraft(row.id) }, size = ButtonSize.Small)
            if (row.stage != AppKnowledgeStage.Verified && !row.replaced) MikaButton(stringResource(R.string.skills_archive), { vm.rejectAppDraft(row.id) }, kind = ButtonKind.Tonal, size = ButtonSize.Small)
        }
    }
}

/** 技能行下面:更新草稿改了哪几行,展开时再加全文(导入的另列来源、附件和导入时的修正)。 */
@Composable
private fun SkillBody(r: SkillRow, expanded: Boolean) = ChangesAndText(r.changedLines, expanded) {
    val body = remember(r.markdown) { if (r.standard) SkillMeta.of(r.markdown).body.ifBlank { r.markdown } else skillPreviewBody(r.markdown) }
    val notes = listOfNotNull(
        r.origin?.let { stringResource(R.string.skill_import_from, it) },
        r.files.takeIf { it.isNotEmpty() }?.let { stringResource(R.string.skill_import_files) + ": " + it.take(20).joinToString(", ") + if (it.size > 20) " …" else "" },
        r.fixes.takeIf { it.isNotEmpty() }?.let { stringResource(R.string.skill_import_fixes) + ": " + it.joinToString(", ", transform = ::fixLabel) },
    )
    notes.forEach { Text(it, Modifier.padding(top = 4.dp), style = MikaType.Hint, color = MikaTheme.colors.ink3) }
    SkillReadingView(body)
}

/** 查上游更新:没变说一声;变了列出改了的行和文件,用户点「更新」才整份换掉(旧版归档,可恢复)。 */
@Composable
private fun UpdateDialog(vm: MemoryViewModel, row: SkillRow, onDone: () -> Unit) {
    val flow = vm.importFlow ?: return onDone()
    val scope = rememberCoroutineScope()
    var state by remember(row.name) { mutableStateOf<Any?>(null) }
    androidx.compose.runtime.LaunchedEffect(row.name) {
        state = try {
            withContext(Dispatchers.IO) { vm.skill(row.name)?.let { flow.checkUpdate(it) } ?: false }
        } catch (e: CancellationException) {
            throw e
        } catch (e: IllegalArgumentException) {
            tr(R.string.skill_import_unsupported)
        } catch (e: IOException) {
            tr(R.string.skill_import_failed, e.message ?: e.javaClass.simpleName)
        }
    }
    val update = state as? SkillImportFlow.Update
    MikaDialog(
        onDismissRequest = onDone,
        title = { Text(stringResource(R.string.skill_check_update)) },
        text = {
            Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                when (val st = state) {
                    null -> Text(stringResource(R.string.loading), style = MikaType.Body)
                    false -> Text(stringResource(R.string.skill_update_none), style = MikaType.Body)
                    is String -> Text(st, style = MikaType.Body, color = MikaTheme.colors.bad)
                    is SkillImportFlow.Update -> {
                        Text(stringResource(R.string.skill_update_available), style = MikaType.Hint, color = MikaTheme.colors.ink3)
                        st.changed.take(200).forEach { Text(it, style = MikaType.Hint, color = if (it.startsWith("+")) MikaTheme.colors.ok else MikaTheme.colors.bad) }
                        if (st.files.isNotEmpty()) Text(stringResource(R.string.skill_update_files, st.files.take(30).joinToString(", ")),
                            Modifier.padding(top = 6.dp), style = MikaType.Hint, color = MikaTheme.colors.ink2)
                        if (row.edited) Text(stringResource(R.string.skill_update_overwrites), Modifier.padding(top = 6.dp), style = MikaType.Hint, color = MikaTheme.colors.warn)
                    }
                }
            }
        },
        confirmButton = {
            if (update != null) TextButton({
                scope.launch {
                    withContext(Dispatchers.IO) { vm.skill(row.name)?.let { flow.applyUpdate(it, update) } }
                    vm.importedSkills(0)
                    vm.say(tr(R.string.skill_update_done))
                    onDone()
                }
            }) { Text(stringResource(R.string.skill_update_apply)) }
            else TextButton(onDone) { Text(stringResource(R.string.ok_yes)) }
        },
        dismissButton = { if (update != null) TextButton(onDone) { Text(stringResource(R.string.cancel)) } },
    )
}

/** Strip only a recognized skill header; horizontal rules in ordinary Markdown are content. */
internal fun skillPreviewBody(markdown: String): String {
    val (metadata, body) = FrontMatter.parse(markdown)
    return if (metadata["name"] is String && body.isNotBlank()) body else markdown
}

/** 一行下面:这份草稿改了哪几行([changed]),展开时再加全文。 */
@Composable
private fun ChangesAndText(changed: List<String>, expanded: Boolean, content: @Composable () -> Unit) {
    val c = MikaTheme.colors
    if (changed.isEmpty() && !expanded) return
    Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 12.dp)) {
        if (changed.isNotEmpty()) {
            Text(stringResource(R.string.skills_changed_lines), style = MikaType.Hint, color = c.ink3)
            changed.forEach { Text(it, style = MikaType.Hint, color = if (it.startsWith("+")) c.ok else c.bad) }
        }
        if (expanded) content()
    }
}

private data class RepoSkillOption(val id: String, val label: String, val desc: String)

private val REPO_SKILL_OPTIONS = listOf(
    RepoSkillOption("skill-creator", "skill-creator", "إنشاء وتطوير مهارات SKILL.md (Anthropic)"),
    RepoSkillOption("mcp-builder", "mcp-builder", "بناء خوادم وأدوات MCP (Anthropic)"),
    RepoSkillOption("coding-agent", "coding-agent", "تشغيل وكلاء البرمجة في الطرفية (OpenClaw)"),
    RepoSkillOption("android-cli", "android-cli", "تطوير وتصحيح أندرويد من سطر الأوامر (Android)"),
    RepoSkillOption("hf-cli", "hf-cli", "إدارة مستودعات ونماذج HuggingFace"),
    RepoSkillOption("termux-cli-tools", "termux-cli-tools", "أدوات Termux و LiteRT-LM و MCP"),
)

@Composable
private fun RepoSkillsDownloadDialog(vm: MemoryViewModel, onDismiss: () -> Unit) {
    val scope = rememberCoroutineScope()
    val c = MikaTheme.colors
    var selected by remember { mutableStateOf(REPO_SKILL_OPTIONS.map { it.id }.toSet()) }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }

    MikaDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text("تنزيل مهارات من المستودع") },
        text = {
            Column(Modifier.fillMaxWidth().heightIn(max = 360.dp).verticalScroll(rememberScrollState())) {
                Text(
                    "حدد المهارات التي تريد تنزيلها من tiqandv-sa/tiqan:",
                    style = MikaType.Hint,
                    color = c.ink2,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
                REPO_SKILL_OPTIONS.forEach { item ->
                    val checked = item.id in selected
                    androidx.compose.foundation.layout.Row(
                        Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                    ) {
                        androidx.compose.material3.Checkbox(
                            checked = checked,
                            enabled = !busy,
                            onCheckedChange = { on ->
                                selected = if (on) selected + item.id else selected - item.id
                            },
                        )
                        Column(Modifier.padding(start = 4.dp)) {
                            Text(item.label, style = MikaType.Body, color = c.ink)
                            Text(item.desc, style = MikaType.Hint, color = c.ink3)
                        }
                    }
                }
                status?.let { msg ->
                    Text(
                        msg,
                        style = MikaType.Hint,
                        color = if (isError) c.bad else c.ok,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !busy && selected.isNotEmpty(),
                onClick = {
                    busy = true
                    isError = false
                    status = "جاري التنزيل..."
                    scope.launch {
                        val client = sa.tiqandv.tiqan.core.net.NetProxy.shared.client()
                        var okCount = 0
                        var lastErr: String? = null
                        withContext(Dispatchers.IO) {
                            for (id in selected) {
                                val url = "https://raw.githubusercontent.com/tiqandv-sa/tiqan/feat/termux-sip-bridge/skills/$id/SKILL.md"
                                try {
                                    val req = okhttp3.Request.Builder().url(url).build()
                                    val md = client.newCall(req).execute().use { resp ->
                                        if (!resp.isSuccessful) error("HTTP ${resp.code}")
                                        resp.body?.string().orEmpty()
                                    }
                                    if (md.isNotBlank()) {
                                        val err = withContext(Dispatchers.Main) { vm.importSkill(md) }
                                        if (err == null) okCount++ else lastErr = err
                                    }
                                } catch (t: Throwable) {
                                    lastErr = "$id: ${t.message}"
                                }
                            }
                        }
                        busy = false
                        if (okCount > 0 && lastErr == null) {
                            status = "تم تنزيل واستيراد $okCount مهارات بنجاح (في قائمة المراجعة/التجربة)."
                            isError = false
                        } else if (okCount > 0) {
                            status = "تم استيراد $okCount مهارات. ملاحظة: $lastErr"
                            isError = false
                        } else {
                            status = lastErr ?: "تعذر تنزيل المهارات"
                            isError = true
                        }
                    }
                },
            ) {
                Text(if (busy) "جاري..." else "تنزيل المحدد")
            }
        },
        dismissButton = {
            TextButton(enabled = !busy, onClick = onDismiss) {
                Text("إغلاق")
            }
        },
    )
}
