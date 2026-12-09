package sa.tiqandv.tiqan.settings.ui

import sa.tiqandv.tiqan.R
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import sa.tiqandv.tiqan.core.device.shell.ShellTransport
import sa.tiqandv.tiqan.ui.components.SelectChip
import sa.tiqandv.tiqan.ui.components.MikaDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import sa.tiqandv.tiqan.core.device.shell.BuiltinShellStatus
import sa.tiqandv.tiqan.settings.Prerequisites
import sa.tiqandv.tiqan.settings.Problem
import sa.tiqandv.tiqan.settings.SystemStatus
import sa.tiqandv.tiqan.ui.components.FooterNote
import sa.tiqandv.tiqan.ui.components.DetailNote
import sa.tiqandv.tiqan.ui.components.GroupCard
import sa.tiqandv.tiqan.ui.components.GroupLabel
import sa.tiqandv.tiqan.ui.components.ListRow
import sa.tiqandv.tiqan.ui.components.SegmentedControl
import sa.tiqandv.tiqan.ui.components.PageScaffold
import sa.tiqandv.tiqan.ui.components.RowChevron
import sa.tiqandv.tiqan.ui.components.RowValue
import sa.tiqandv.tiqan.ui.components.TileTone
import sa.tiqandv.tiqan.ui.components.ValueTone
import sa.tiqandv.tiqan.ui.components.focusHighlightTarget
import sa.tiqandv.tiqan.ui.theme.MikaIcons
import sa.tiqandv.tiqan.ui.theme.MikaTheme
import sa.tiqandv.tiqan.memory.ui.Link

/** 设置 › 手机操作:权限与配对的状态,重新配对、解除配对。Root 能力集中在高级与其他的独立页面。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PhoneOpsScreen(
    status: SystemStatus,
    androidRelease: String,
    onProblem: (Problem) -> Unit,
    onRepair: () -> Unit,
    onUnpair: () -> Unit,
    onBack: () -> Unit,
    onSelectTransport: (ShellTransport) -> Unit = {},
    onGrantAPatch: () -> Unit = {},
    onOpenAPatchGuide: () -> Unit = {},
    onRefreshAPatch: () -> Unit = {},
) {
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { onRefreshAPatch() }
    val check = Prerequisites.check(status, hasMainModel = true)
    var confirmUnpair by remember { mutableStateOf(false) }
    PageScaffold(stringResource(R.string.settings_phone_ops), onBack) {
        GroupLabel(stringResource(R.string.settings_status))
        GroupCard {
            val (a11yText, a11yTone) = StatusCopy.accessibilityValue(status.accessibility)
            ListRow(
                MikaIcons.Hand, stringResource(R.string.settings_a11y), first = true,
                onClick = check.problems.firstOrNull { it is Problem.Accessibility }?.let { { onProblem(it) } },
                modifier = Modifier.focusHighlightTarget(SettingsFocusKey.ACCESSIBILITY),
            ) { RowValue(a11yText, a11yTone) }
            // 安卓 12 以下手机功能不可用,不列这一行(系统版本那一行已说明)
            if (status.sdkInt >= Prerequisites.MIN_SDK) {
                val helper = status.builtinShell
                val (hText, hTone) = PhoneSetupCopy.statusValue(helper)
                val reconnect = PhoneSetupCopy.canReconnect(helper)
                ListRow(
                    MikaIcons.Link, PhoneSetupCopy.ROW_TITLE,
                    // 右边的值已说明状态;只有连不上时才在下面说原因
                    if (reconnect && helper is BuiltinShellStatus.Failed) PhoneSetupCopy.failure(helper.reason).title else null,
                    onClick = { onProblem(Problem.PhoneHelper(helper)) },
                ) { if (reconnect) RowValue(PhoneSetupCopy.RECONNECT, ValueTone.Link) else RowValue(hText, hTone) }
                val apatch = status.apatch
                val apatchValue = stringResource(
                    when {
                        !apatch.installed -> R.string.phone_apatch_not_installed
                        !apatch.running -> R.string.phone_apatch_not_running
                        !apatch.permissionGranted -> R.string.phone_apatch_perm_needed
                        else -> R.string.phone_apatch_ready
                    }
                )
                val apatchTone = when {
                    apatch.ready -> ValueTone.Ok
                    !apatch.permissionGranted && apatch.running -> ValueTone.Bad
                    status.shellTransport == ShellTransport.APatch -> ValueTone.Bad
                    else -> ValueTone.Plain
                }
                val apatchTileTone = when (apatchTone) {
                    ValueTone.Ok -> TileTone.Ok
                    ValueTone.Bad -> TileTone.Bad
                    ValueTone.Warn -> TileTone.Warn
                    else -> TileTone.Neutral
                }
                ListRow(
                    MikaIcons.Shield,
                    stringResource(R.string.phone_apatch_group),
                    subtitle = apatchValue,
                    tone = apatchTileTone,
                    onClick = if (apatch.installed || apatch.running) onGrantAPatch else onOpenAPatchGuide,
                    modifier = Modifier.testTag("phone-apatch-status").focusHighlightTarget(SettingsFocusKey.apatch),
                ) { RowChevron() }
            }
            val tooOld = status.sdkInt < Prerequisites.MIN_SDK
            val focusWarning = Problem.FocusMayLeak in check.problems
            ListRow(
                MikaIcons.Phone, stringResource(R.string.settings_system_version),
                when {
                    tooOld -> stringResource(R.string.settings_android, androidRelease)
                    focusWarning -> stringResource(R.string.settings_android_focus, androidRelease)
                    else -> null
                },
                onClick = when {
                    tooOld -> ({ onProblem(Problem.SystemTooOld) })
                    focusWarning -> ({ onProblem(Problem.FocusMayLeak) })
                    else -> null
                },
            ) {
                when {
                    tooOld -> RowValue(stringResource(R.string.pill_unsupported), ValueTone.Bad)
                    focusWarning -> RowValue(stringResource(R.string.pill_available), ValueTone.Plain)
                    else -> RowValue(stringResource(R.string.settings_android, androidRelease))
                }
            }
        }
        if (status.sdkInt >= Prerequisites.MIN_SDK) {
            GroupLabel(stringResource(R.string.phone_transport_title))
            GroupCard(note = stringResource(R.string.phone_transport_sub)) {
                Box(Modifier.fillMaxWidth().focusHighlightTarget(SettingsFocusKey.SHELL_TRANSPORT)) {
                    // 固定三选一,和其它页面一样用分段控件
                    val options = listOf(
                        ShellTransport.Auto to stringResource(R.string.phone_transport_auto),
                        ShellTransport.WirelessDebugging to stringResource(R.string.phone_transport_wireless),
                        ShellTransport.APatch to stringResource(R.string.phone_transport_apatch),
                    )
                    SegmentedControl(
                        options.map { it.second },
                        options.indexOfFirst { it.first == status.shellTransport },
                        { onSelectTransport(options[it].first) },
                        Modifier.padding(12.dp),
                        tags = options.map { "phone-transport-${it.first.name}" },
                    )
                }
            }

            val apatch = status.apatch
            val permNeeded = apatch.running && !apatch.permissionGranted
            GroupLabel(stringResource(R.string.phone_apatch_group))
            GroupCard(note = stringResource(R.string.phone_apatch_footer)) {
                val actionTitle = stringResource(
                    if (permNeeded) R.string.phone_apatch_grant
                    else R.string.phone_apatch_open_app
                )
                ListRow(
                    MikaIcons.Shield,
                    actionTitle,
                    // Surface the status text as subtitle when permission is needed so
                    // the user immediately understands why the row is highlighted red.
                    subtitle = if (permNeeded) stringResource(R.string.phone_apatch_perm_needed) else null,
                    first = true,
                    tone = if (permNeeded) TileTone.Bad else TileTone.Neutral,
                    onClick = if (apatch.installed || apatch.running) onGrantAPatch else onOpenAPatchGuide,
                    modifier = Modifier.testTag("phone-apatch-action"),
                ) { RowChevron() }
                if (!apatch.installed || !apatch.running) {
                    ListRow(
                        MikaIcons.Book,
                        stringResource(R.string.phone_apatch_guide),
                        onClick = onOpenAPatchGuide,
                        modifier = Modifier.testTag("phone-apatch-guide"),
                    ) { RowChevron() }
                }
            }

            PhoneDataSection()

            GroupLabel(stringResource(R.string.phone_channel))
            GroupCard {
                ListRow(MikaIcons.Link, PhoneSetupCopy.REPAIR, first = true, onClick = onRepair) {
                    RowChevron()
                }
                val paired = status.wirelessPaired ?: (status.builtinShell != BuiltinShellStatus.NotPaired)
                ListRow(
                    MikaIcons.Close, PhoneSetupCopy.UNPAIR,
                    titleColor = if (paired) MikaTheme.colors.bad else MikaTheme.colors.ink3,
                    tone = if (paired) TileTone.Bad else TileTone.Neutral,
                    onClick = if (paired) ({ confirmUnpair = true }) else null,
                )
            }
            DetailNote(
                PhoneSetupCopy.usageSummary(status.helperRestart),
                PhoneSetupCopy.usageNote(status.helperRestart),
                Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
            )
        }
    }
    if (confirmUnpair) {
        MikaDialog(
            onDismissRequest = { confirmUnpair = false },
            title = { Text(PhoneSetupCopy.UNPAIR_TITLE) },
            text = { Text(PhoneSetupCopy.UNPAIR_BODY) },
            confirmButton = {
                TextButton({ confirmUnpair = false; onUnpair() }) { Text(PhoneSetupCopy.UNPAIR_CONFIRM, color = MikaTheme.colors.bad) }
            },
            dismissButton = { TextButton({ confirmUnpair = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

// ---------- 通知 ----------
