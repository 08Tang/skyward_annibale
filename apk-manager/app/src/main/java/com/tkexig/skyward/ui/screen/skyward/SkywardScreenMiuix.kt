package com.tkexig.skyward.ui.screen.skyward

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Brightness4
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tkexig.skyward.data.skyward.Feature
import com.tkexig.skyward.data.skyward.SkywardConfig
import com.tkexig.skyward.data.skyward.SkywardDevice
import com.tkexig.skyward.data.skyward.SkywardSettings
import com.tkexig.skyward.ui.component.miuix.AppCard
import com.tkexig.skyward.ui.component.miuix.AppScaffold
import com.tkexig.skyward.ui.component.miuix.modifier.blockHorizontalNestedScroll
import com.tkexig.skyward.ui.component.miuix.modifier.consumeHorizontalDrags
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.preference.OverlayDropdownPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.basic.Slider
import kotlin.math.roundToInt
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * Skyward 配置页（Miuix 皮肤）。
 *
 * 每一项都只改内存里的 [SkywardSettings]，点「保存到 Skyward」才写回
 * /metadata/skyward/settings.json——拖滑块不该一路往分区里写。
 *
 * 用的都是 Miuix 自己的 preference 组件，和设置页长得一样：这一页在
 * 底栏里和「设置」并排，样式对不上会很扎眼。
 */
@Composable
fun SkywardScreenMiuix(
    state: SkywardUiState,
    bottomInnerPadding: Dp,
    actions: SkywardActions,
) {
    val colorScheme = MiuixTheme.colorScheme
    val scrollState = rememberScrollState()
    var showWlan by remember { mutableStateOf(false) }
    var showTimeZone by remember { mutableStateOf(false) }

    // 这一页没有 topBar，状态栏的区域得自己让开。
    //
    // 用 statusBarsPadding() 而不是 AppScaffold 的 contentWindowInsets：
    // 这一页活在 MainActivity 的 pager 里，外层 Scaffold 已经把 top inset
    // 算掉了，内层再要一次拿到的是 0，第一张卡就压在通知栏底下。Material
    // 版一直是这么写的，两版现在一致。
    AppScaffold { _ ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .statusBarsPadding()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Spacer(Modifier.height(8.dp))

            // 机型与作者。机型可以点开换——认错机型时（改过代号、或者用着
            // 别的机型的适配）能手动指过去，而不是只能接受猜出来的那个。
            AppCard {
                val current = state.device
                DevicePicker(
                    current = current,
                    known = state.knownDevices,
                    codename = state.codenameOfThisDevice,
                    onSelect = actions.onSelectDevice,
                )
                // 作者这一行是手写的 Text，preference 组件自带的左右留白它没有，
                // 不给就会贴到圆角上被切掉一截。
                Text(
                    text = "作者：" + (current?.author ?: "未适配"),
                    style = MiuixTheme.textStyles.body2,
                    color = colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )
                // 配置项是这份适配列的，没有适配就一项都不显示；说一句，免得
                // 让人以为下面读失败了。
                if (current == null) {
                    Text(
                        text = "这台机器还没有适配，配置项不显示。可以点上面的机型手动选一个。",
                        style = MiuixTheme.textStyles.footnote1,
                        color = colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    )
                }
            }

            if (state.loading) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 40.dp),
                    horizontalArrangement = Arrangement.Center,
                ) { CircularProgressIndicator() }
                return@Column
            }

            if (!state.hasRoot) {
                AppCard {
                    Text(
                        text = "读取 Skyward 配置需要 root。",
                        style = MiuixTheme.textStyles.body1,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "配置在 ${SkywardConfig.FILE}，只有 root 能挂上 /metadata。",
                        style = MiuixTheme.textStyles.body2,
                        color = colorScheme.onSurfaceVariantSummary,
                    )
                }
                Spacer(Modifier.height(bottomInnerPadding + 24.dp))
                return@Column
            }

            val settings = state.settings ?: SkywardSettings()

            // 配置项是机型适配的一部分：没认出来就一项都不给。这些项本来
            // 就是照着 K90 的适配列的，摆在别的机器上既不知道对不对，也容易
            // 让人以为能改。
            fun has(feature: Feature): Boolean = state.device?.supports(feature) == true

            // ---- 充电 ----
            if (has(Feature.ChargeMode) || has(Feature.ThermalGuard)) AppCard {
                ChargeModePreference(
                    current = settings.chargeMode,
                    onSelect = { mode -> actions.onEdit { it.copy(chargeMode = mode) } },
                )
                SwitchPreference(
                    title = "温控保护",
                    summary = "电池过热时降档充电",
                    startAction = { PreferenceIcon(Icons.Rounded.BatteryFull) },
                    checked = settings.thermalGuard,
                    onCheckedChange = { on -> actions.onEdit { it.copy(thermalGuard = on) } },
                )
                if (settings.thermalGuard) {
                    // 40 到 55 是 Skyward 自己的上下限（THERMAL_LIMIT_LEAST/MOST），
                    // 超出这个范围 recovery 会当作没设过。
                    StepperPreference(
                        title = "温控",
                        value = settings.thermalLimit,
                        unit = "°C",
                        range = 40..55,
                        onChange = { v -> actions.onEdit { it.copy(thermalLimit = v) } },
                    )
                }
            }

            // ---- 语言 ----
            if (has(Feature.Language)) AppCard {
                LanguagePreference(
                    current = settings.language,
                    onChange = { locale -> actions.onEdit { it.copy(language = locale) } },
                )
            }

            // ---- 显示 ----
            if (has(Feature.Brightness)) AppCard {
                SwitchPreference(
                    title = "深色模式",
                    summary = "Skyward Recovery 界面用深色",
                    startAction = { PreferenceIcon(Icons.Rounded.DarkMode) },
                    checked = settings.dark,
                    onCheckedChange = { on -> actions.onEdit { it.copy(dark = on) } },
                )
                BrightnessPreference(
                    value = settings.brightness,
                    onChange = { v -> actions.onEdit { it.copy(brightness = v) } },
                )
                ScreenOffPreference(
                    seconds = settings.screenOff,
                    onChange = { v -> actions.onEdit { it.copy(screenOff = v) } },
                )
                // file_transfer 就是 MTP：打开时插上电脑能在资源管理器里看到
                // 内部存储。recovery 那边的开关也叫「文件传输」。
                if (has(Feature.FileTransfer)) {
                    SwitchPreference(
                        title = "MTP",
                        summary = "插上电脑时把内部存储给它",
                        startAction = { PreferenceIcon(Icons.Rounded.Usb) },
                        checked = settings.fileTransfer,
                        onCheckedChange = { on -> actions.onEdit { it.copy(fileTransfer = on) } },
                    )
                }
                if (has(Feature.Vibration)) {
                    SwitchPreference(
                        title = "振动",
                        summary = "按键时振动",
                        startAction = { PreferenceIcon(Icons.Rounded.Swipe) },
                        checked = settings.vibrate,
                        onCheckedChange = { on -> actions.onEdit { it.copy(vibrate = on) } },
                    )
                    if (settings.vibrate) {
                        VibrationPreference(
                            value = settings.vibration,
                            onChange = { v -> actions.onEdit { it.copy(vibration = v) } },
                        )
                    }
                }
            }

            // ---- 时间 ----
            if (has(Feature.TimeZone)) AppCard {
                SwitchPreference(
                    title = "跟随系统时区",
                    summary = "关闭后用手动指定的时区",
                    startAction = { PreferenceIcon(Icons.Rounded.Schedule) },
                    checked = settings.followSystemTimeZone,
                    onCheckedChange = { on -> actions.onEdit { it.copy(followSystemTimeZone = on) } },
                )
                if (!settings.followSystemTimeZone) {
                    ArrowValuePreference(
                        title = "时区",
                        value = settings.timeZone,
                        icon = Icons.Rounded.Language,
                        onClick = { showTimeZone = !showTimeZone },
                    )
                    // 展开/收起用动画：直接出现的话，下面一整块内容会「跳」
                    // 一下，手指还停在按钮上时看不出是哪一块变了。
                    AnimatedVisibility(
                        visible = showTimeZone,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut(),
                    ) {
                        Column {
                            Spacer(Modifier.height(8.dp))
                            TimeZoneEditor(
                                initial = settings.timeZone,
                                onApply = { zone ->
                                    actions.onEdit { it.copy(timeZone = zone) }
                                    showTimeZone = false
                                },
                            )
                        }
                    }
                }
            }

            // ---- Root ----
            // 装完之后自动拿哪个 Root 去修补新槽。三个值照
            // crates/skyward-ui/src/app/prefs.rs 的 AutoRoot::name()。
            if (has(Feature.AutoRoot)) AppCard {
                val roots = listOf("none" to "不自动", "kernelsu" to "KernelSU", "magisk" to "Magisk")
                val at = roots.indexOfFirst { it.first == settings.autoRoot }.coerceAtLeast(0)
                OverlayDropdownPreference(
                    title = "自动 Root",
                    summary = roots[at].second,
                    startAction = { PreferenceIcon(Icons.Rounded.Security) },
                    items = roots.map { it.second },
                    selectedIndex = at,
                    onSelectedIndexChange = { i -> actions.onEdit { it.copy(autoRoot = roots[i].first) } },
                )
                if (has(Feature.Install)) {
                    SwitchPreference(
                        title = "校验签名",
                        summary = "安装时检查刷入包的签名",
                        startAction = { PreferenceIcon(Icons.Rounded.Verified) },
                        checked = settings.install.checkSignature,
                        onCheckedChange = { on ->
                            actions.onEdit { it.copy(install = it.install.copy(checkSignature = on)) }
                        },
                    )
                    SwitchPreference(
                        title = "保留 Recovery",
                        summary = "刷入后不覆盖原有的 recovery",
                        startAction = { PreferenceIcon(Icons.Rounded.History) },
                        checked = settings.install.keepRecovery,
                        onCheckedChange = { on ->
                            actions.onEdit { it.copy(install = it.install.copy(keepRecovery = on)) }
                        },
                    )
                }
            }

            // ---- 日志 ----
            // 两种日志、两个存放处，取值照 settings.rs 的 LOGS 和 LOG_PLACES。
            if (has(Feature.Logs)) AppCard {
                val places = listOf("temporary" to "临时目录", "storage" to "内部存储")
                val at = places.indexOfFirst { it.first == settings.logs.to }.coerceAtLeast(0)
                OverlayDropdownPreference(
                    title = "日志存放",
                    summary = places[at].second,
                    startAction = { PreferenceIcon(Icons.Rounded.Description) },
                    items = places.map { it.second },
                    selectedIndex = at,
                    onSelectedIndexChange = { i -> actions.onEdit { it.copy(logs = it.logs.copy(to = places[i].first)) } },
                )
                SwitchPreference(
                    title = "Recovery 日志",
                    summary = "收 recovery 自己的日志",
                    startAction = { PreferenceIcon(Icons.Rounded.BugReport) },
                    checked = "recovery" in settings.logs.kinds,
                    onCheckedChange = { on ->
                        actions.onEdit { it.copy(logs = it.logs.copy(kinds = it.logs.kinds.toggle("recovery", on))) }
                    },
                )
                SwitchPreference(
                    title = "内核日志",
                    summary = "收 dmesg",
                    startAction = { PreferenceIcon(Icons.Rounded.Memory) },
                    checked = "kernel" in settings.logs.kinds,
                    onCheckedChange = { on ->
                        actions.onEdit { it.copy(logs = it.logs.copy(kinds = it.logs.kinds.toggle("kernel", on))) }
                    },
                )
            }

            // ---- 网络 ----
            if (has(Feature.WlanStatic)) AppCard {
                val wlan: SkywardSettings.StaticV4? = settings.wlanStatic
                ArrowValuePreference(
                    title = "静态 IP",
                    value = if (wlan == null) "使用 DHCP" else wlan.address,
                    icon = Icons.Rounded.Wifi,
                    onClick = { showWlan = !showWlan },
                )
                if (wlan != null) {
                    ArrowValuePreference("掩码", wlan.mask, null, onClick = { showWlan = true })
                    ArrowValuePreference("网关", wlan.gateway, null, onClick = { showWlan = true })
                    ArrowValuePreference("DNS", wlan.dns, null, onClick = { showWlan = true })
                }
                AnimatedVisibility(
                    visible = showWlan,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut(),
                ) {
                    Column {
                        Spacer(Modifier.height(8.dp))
                        WlanStaticEditor(
                            initial = wlan,
                            onApply = { v ->
                                actions.onEdit { it.copy(wlanStatic = v) }
                                showWlan = false
                            },
                        )
                    }
                }
            }

            // ---- 配置文件 ----
            // 只剩「在不在」这一条：重新读取和导入都去掉了，进页面时本来
            // 就会读一次，导入一份别人的 JSON 则容易把机器上的配置弄成
            // 不适配这台机器的样子。
            if (has(Feature.Backup)) AppCard {
                // 备份哪些分区、存到哪，都在这里改；取值照 settings.rs 的
                // PARTS 和 STORAGE / USB_DRIVE。
                val parts = listOf("boot", "system", "data", "media", "modem")
                val places = listOf("storage" to "内部存储", "usb_drive" to "U 盘")
                val at = places.indexOfFirst { it.first == settings.backup.to }.coerceAtLeast(0)
                OverlayDropdownPreference(
                    title = "备份到",
                    summary = places[at].second,
                    startAction = { PreferenceIcon(Icons.Rounded.Save) },
                    items = places.map { it.second },
                    selectedIndex = at,
                    onSelectedIndexChange = { i -> actions.onEdit { it.copy(backup = it.backup.copy(to = places[i].first)) } },
                )
                parts.forEach { part ->
                    SwitchPreference(
                        title = part,
                        checked = part in settings.backup.parts,
                        onCheckedChange = { on ->
                            actions.onEdit { it.copy(backup = it.backup.copy(parts = it.backup.parts.toggle(part, on))) }
                        },
                    )
                }
                SwitchPreference(
                    title = "压缩",
                    summary = "备份时压缩镜像",
                    checked = settings.backup.compress,
                    onCheckedChange = { on -> actions.onEdit { it.copy(backup = it.backup.copy(compress = on)) } },
                )
                SwitchPreference(
                    title = "校验",
                    summary = "备份后核对一遍",
                    checked = settings.backup.verify,
                    onCheckedChange = { on -> actions.onEdit { it.copy(backup = it.backup.copy(verify = on)) } },
                )
            }

            // 出错时也在底部提示，不在顶上压一条红字：读配置失败时整页都没
            // 内容，顶上一条红字既显眼又说不出该做什么。
            state.error?.let { msg ->
                AppCard {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = colorScheme.onSurfaceVariantSummary,
                        )
                        Text(
                            text = msg,
                            style = MiuixTheme.textStyles.body2,
                            color = colorScheme.onSurfaceVariantSummary,
                        )
                    }
                }
            }

            state.message?.let { msg ->
                AppCard {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = colorScheme.primary,
                        )
                        Text(
                            text = msg,
                            style = MiuixTheme.textStyles.body2,
                            color = colorScheme.primary,
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            if (state.device != null) {
                TextButton(
                    text = "保存到 Skyward",
                    onClick = actions.onSave,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Spacer(Modifier.height(bottomInnerPadding + 24.dp))
        }
    }
}

@Composable
private fun PreferenceIcon(icon: ImageVector) {
    Icon(
        imageVector = icon,
        contentDescription = null,
        modifier = Modifier.padding(end = 6.dp).size(22.dp),
        tint = MiuixTheme.colorScheme.onBackground,
    )
}

/**
 * 机型选择。
 *
 * 样式和「自动灭屏」那些一样：一行标题加当前值，点开是选择框。认错机型时
 * 可以手动换——改过 `ro.product.device` 的机器，或者拿别的机型的适配先用
 * 着，都不该只能接受自动猜出来的那个。
 *
 * 第一项「自动」回到按代号匹配的结果。
 */
@Composable
private fun DevicePicker(
    current: SkywardDevice?,
    known: List<SkywardDevice>,
    codename: String,
    onSelect: (SkywardDevice?) -> Unit,
) {
    if (known.isEmpty()) {
        Text(
            text = "机型：未适配（${codename.ifBlank { "未知代号" }}）",
            style = MiuixTheme.textStyles.body1,
        )
        return
    }

    val items = listOf("自动（${codename.ifBlank { "未知代号" }}）") + known.map { it.name }
    val selected = known.indexOfFirst { it.codename == current?.codename }
        .let { if (it < 0) 0 else it + 1 }

    OverlayDropdownPreference(
        title = "机型",
        summary = current?.name ?: "未适配",
        items = items,
        selectedIndex = selected,
        onSelectedIndexChange = { index ->
            onSelect(if (index == 0) null else known[index - 1])
        },
    )
}

/**
 * 充电三档。
 *
 * 用下拉而不是并排三个按钮：档位名字长短不一，并排会挤成三行字；下拉和
 * 设置页里其它多选项长得一样。
 */
@Composable
private fun ChargeModePreference(current: String, onSelect: (String) -> Unit) {
    val modes = listOf("plain" to "普通", "fast" to "快充", "fastest" to "最快")
    OverlayDropdownPreference(
        title = "充电档位",
        summary = when (current) {
            "plain" -> "由内核按电池状态限流"
            "fast" -> "跳过电池校验，按普通快充供电"
            "fastest" -> "校验充电器，按充电器能给的最大功率"
            else -> current
        },
        startAction = { PreferenceIcon(Icons.Rounded.FlashOn) },
        items = modes.map { it.second },
        selectedIndex = modes.indexOfFirst { it.first == current }.coerceAtLeast(0),
        onSelectedIndexChange = { index -> onSelect(modes[index].first) },
    )
}

/**
 * 语言。
 *
 * 只有三种，照 crates/skyward-ui/build.rs 里 `Lang::ALL` 的顺序：简体、
 * 繁体、英文。文件里存的是 locale 名，不是 enum 序号。
 *
 * 「跟随系统」对应 `language: null`——recovery 于是说系统说的那种语言。
 * 这跟存 `"zh-Hans"` 是两回事：后者把语言钉死了，系统换成英文它还是中文。
 */
@Composable
private fun LanguagePreference(current: String?, onChange: (String?) -> Unit) {
    val options = listOf(
        null to "跟随系统",
        "zh-Hans" to "简体中文",
        "zh-Hant" to "繁體中文",
        "en" to "English",
    )
    val index = options.indexOfFirst { it.first == current }.coerceAtLeast(0)
    OverlayDropdownPreference(
        title = "语言",
        summary = options[index].second,
        startAction = { PreferenceIcon(Icons.Rounded.Language) },
        items = options.map { it.second },
        selectedIndex = index,
        onSelectedIndexChange = { onChange(options[it].first) },
    )
}

/**
 * 亮度。
 *
 * 用滑块不用加减按钮：亮度是连续量，一格一格点太慢，而 recovery 那边本来
 * 也是拖的。值直接存 0..1 的浮点，和文件里的 brightness 一致，不做百分数
 * 换算——换算会引入取整误差，写回去就和人设的不一样了。
 */
@Composable
private fun BrightnessPreference(value: Float, onChange: (Float) -> Unit) {
    // 拖的时候先只动本地状态，松手才写回 state：每动一像素都写一次会让整个
    // 页面重组，滑起来发涩。
    var dragging by remember(value) { mutableStateOf(value) }
    val colorScheme = MiuixTheme.colorScheme
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(text = "亮度", style = MiuixTheme.textStyles.body1)
            Text(
                text = "${(dragging * 100).roundToInt()}%",
                style = MiuixTheme.textStyles.body1,
                color = colorScheme.onSurfaceVariantSummary,
            )
        }
        Slider(
            value = dragging,
            onValueChange = { dragging = it },
            onValueChangeFinished = { onChange(dragging) },
            // 10% 是 recovery 的亮度下限：再低屏幕就看不清了。
            valueRange = 0.1f..1f,
            // 主题开了 CrossAxisInterceptor 时，pager 从嵌套滚动里读到横向
            // 位移就翻页，滑块拖不动；这一层把横向偏移截住。
            modifier = Modifier
                .consumeHorizontalDrags()
                .blockHorizontalNestedScroll(),
        )
    }
}

/**
 * 振动强度。
 *
 * 和亮度一样是 0..1 的连续量，用滑块。只有振动开着时才出现——关着的时候
 * 拖它没有意义。
 */
@Composable
private fun VibrationPreference(value: Float, onChange: (Float) -> Unit) {
    var dragging by remember(value) { mutableStateOf(value) }
    val colorScheme = MiuixTheme.colorScheme
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(text = "振动强度", style = MiuixTheme.textStyles.body1)
            Text(
                text = "${(dragging * 100).roundToInt()}%",
                style = MiuixTheme.textStyles.body1,
                color = colorScheme.onSurfaceVariantSummary,
            )
        }
        Slider(
            value = dragging,
            onValueChange = { dragging = it },
            onValueChangeFinished = { onChange(dragging) },
            valueRange = 0f..1f,
            modifier = Modifier
                .consumeHorizontalDrags()
                .blockHorizontalNestedScroll(),
        )
    }
}

/**
 * 灭屏时间。
 *
 * 不是连续的秒数：Skyward 那边是七个固定档（15 秒到 10 分钟，加一个「不
 * 灭屏」），存的是秒。这里按档给，滑块停不到 recovery 不认的值上。
 */
@Composable
private fun ScreenOffPreference(seconds: Long, onChange: (Long) -> Unit) {
    val steps = listOf(15L to "15 秒", 30L to "30 秒", 60L to "1 分钟",
        120L to "2 分钟", 300L to "5 分钟", 600L to "10 分钟", 0L to "不灭屏")
    val index = steps.indexOfFirst { it.first == seconds }.let { if (it < 0) 2 else it }
    OverlayDropdownPreference(
        title = "自动灭屏",
        summary = steps[index].second,
        startAction = { PreferenceIcon(Icons.Rounded.Brightness4) },
        items = steps.map { it.second },
        selectedIndex = index,
        onSelectedIndexChange = { onChange(steps[it].first) },
    )
}

/**
 * 手填时区。
 *
 * 不做下拉列表：Skyward 认的是 tz 数据库里的名字，几百个，下拉里翻起来
 * 比打字慢。填错了 `ZoneId.of` 会抛，那就把错误显示出来而不是悄悄写进去。
 */
@Composable
private fun TimeZoneEditor(
    initial: String,
    onApply: (String) -> Unit,
) {
    var text by remember { mutableStateOf(initial) }
    val valid = runCatching { java.time.ZoneId.of(text.trim()) }.isSuccess

    Column(modifier = Modifier.fillMaxWidth()) {
        TextField(
            value = text,
            onValueChange = { text = it },
            label = "时区，例如 Asia/Shanghai",
            modifier = Modifier.fillMaxWidth(),
        )
        if (!valid && text.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = "这不是一个时区名",
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
        }
        Spacer(Modifier.height(8.dp))
        TextButton(
            text = "应用",
            onClick = { onApply(text.trim()) },
            modifier = Modifier.fillMaxWidth(),
            enabled = valid,
        )
    }
}

/**
 * 手动指定 IPv4。
 *
 * 四项填全就写进配置（Skyward 就不再走 DHCP），清空地址就退回 DHCP。
 * 只校验是不是像个 IPv4：能不能通要看实际网络，拦在这里没有意义。
 */
@Composable
private fun WlanStaticEditor(
    initial: SkywardSettings.StaticV4?,
    onApply: (SkywardSettings.StaticV4?) -> Unit,
) {
    var address by remember { mutableStateOf(initial?.address.orEmpty()) }
    var mask by remember { mutableStateOf(initial?.mask ?: "255.255.255.0") }
    var gateway by remember { mutableStateOf(initial?.gateway.orEmpty()) }
    var dns by remember { mutableStateOf(initial?.dns.orEmpty()) }

    Column(modifier = Modifier.fillMaxWidth()) {
        TextField(value = address, onValueChange = { address = it }, label = "地址",
            modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(6.dp))
        TextField(value = mask, onValueChange = { mask = it }, label = "掩码",
            modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(6.dp))
        TextField(value = gateway, onValueChange = { gateway = it }, label = "网关",
            modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(6.dp))
        TextField(value = dns, onValueChange = { dns = it }, label = "DNS（可空，空则用网关）",
            modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(
                text = "用 DHCP",
                onClick = { onApply(null) },
                modifier = Modifier.weight(1f),
            )
            TextButton(
                text = "应用",
                onClick = {
                    val addr = address.trim()
                    if (addr.isEmpty()) {
                        onApply(null)
                    } else {
                        onApply(
                            SkywardSettings.StaticV4(
                                address = addr,
                                mask = mask.trim().ifBlank { "255.255.255.0" },
                                gateway = gateway.trim(),
                                dns = dns.trim(),
                            )
                        )
                    }
                },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/**
 * 一行值，右边跟箭头，和设置页一致。
 *
 * [onClick] 为空时是只读的；给了就可以点进去改——之前全都写死成空操作，
 * 所以「静态 IP」「时区」这些点了没反应。
 */
@Composable
private fun ArrowValuePreference(
    title: String,
    value: String,
    icon: ImageVector?,
    onClick: (() -> Unit)? = null,
) {
    top.yukonga.miuix.kmp.preference.ArrowPreference(
        title = title,
        summary = value.ifBlank { "—" },
        startAction = icon?.let { { PreferenceIcon(it) } },
        onClick = onClick ?: {},
    )
}

/**
 * 加减号调一个整数。
 *
 * Miuix 没有现成的数值组件，这里自己画一行：左边标题，右边 − 值 +。
 */
@Composable
private fun StepperPreference(
    title: String,
    value: Int,
    unit: String,
    range: IntRange,
    step: Int = 1,
    onChange: (Int) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp, horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
    ) {
        Text(text = title, style = MiuixTheme.textStyles.body1)
        Row(
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            TextButton(
                text = "−",
                onClick = { onChange((value - step).coerceIn(range.first, range.last)) },
                enabled = value > range.first,
            )
            Text(
                text = "$value$unit",
                style = MiuixTheme.textStyles.body1,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            TextButton(
                text = "+",
                onClick = { onChange((value + step).coerceIn(range.first, range.last)) },
                enabled = value < range.last,
            )
        }
    }
}
