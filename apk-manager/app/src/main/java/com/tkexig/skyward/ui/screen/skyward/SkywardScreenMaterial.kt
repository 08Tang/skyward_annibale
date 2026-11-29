package com.tkexig.skyward.ui.screen.skyward

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Slider
import kotlin.math.roundToInt
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tkexig.skyward.data.skyward.Feature
import com.tkexig.skyward.data.skyward.SkywardConfig
import com.tkexig.skyward.data.skyward.SkywardSettings
import com.tkexig.skyward.ui.component.material.SegmentedColumn
import com.tkexig.skyward.ui.component.material.SegmentedDropdownItem
import com.tkexig.skyward.ui.component.material.SegmentedListItem
import com.tkexig.skyward.ui.component.material.SegmentedSwitchItem

/**
 * Skyward 配置页（Material 皮肤）。
 *
 * 和 Miuix 版共用 [SkywardViewModel]：改动先落在内存里，点「保存到 Skyward」
 * 才写 /metadata/skyward/settings.json。
 */
@Composable
fun SkywardScreenMaterial(
    state: SkywardUiState,
    bottomInnerPadding: Dp,
    actions: SkywardActions,
) {
    val scrollState = rememberScrollState()
    var showWlan by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(scrollState)
            // 这一页没有 topBar，状态栏区域得自己让开。
            .statusBarsPadding()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Spacer(Modifier.height(8.dp))

        if (state.loading) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 40.dp),
                horizontalArrangement = Arrangement.Center,
            ) { CircularProgressIndicator() }
            return@Column
        }

        // 机型卡片
        SegmentedColumn {
            item {
                val device = state.device
                val known = state.knownDevices
                if (known.isEmpty()) {
                    SegmentedListItem(
                        headlineContent = { Text("未适配的机型") },
                        supportingContent = {
                            Text("代号 ${state.codenameOfThisDevice.ifBlank { "未知" }}，配置项按通用处理")
                        },
                    )
                } else {
                    // 「自动」写机型名，不写代号；理由见 Miuix 版。
                    val autoLabel = "自动（${state.detectedDevice?.name ?: state.codenameOfThisDevice.ifBlank { "未识别" }}）"
                    val items = listOf(autoLabel) + known.map { it.name }
                    // 只看「是不是自动」，理由见 Miuix 版。
                    val at = if (state.deviceIsAutomatic) 0
                             else known.indexOfFirst { it.codename == device?.codename } + 1
                    SegmentedDropdownItem(
                        title = "机型",
                        summary = device?.name ?: "未适配",
                        items = items,
                        selectedIndex = at,
                        onItemSelected = { index ->
                            actions.onSelectDevice(if (index == 0) null else known[index - 1])
                        },
                    )
                }
            }
            if (state.device != null) {
                item {
                    SegmentedListItem(
                        headlineContent = { Text("适配者") },
                        supportingContent = { Text(state.device.author) },
                    )
                }
            }
        }

        if (!state.hasRoot) {
            SegmentedColumn {
                item {
                    SegmentedListItem(
                        headlineContent = { Text("Skyward Manager 需要 root") },
                        supportingContent = { Text("没有 root 读不到 ${SkywardConfig.FILE}。") },
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            return@Column
        }

        val settings = state.settings ?: SkywardSettings()

        fun has(feature: Feature): Boolean = state.device?.supports(feature) == true

        // ---- 充电 ----
        if (has(Feature.ChargeMode) || has(Feature.ThermalGuard)) SegmentedColumn(title = "充电") {
            item {
                SegmentedListItem(
                    headlineContent = { Text("充电档位") },
                    supportingContent = {
                        Text("当前：${chargeModeLabel(settings.chargeMode)}")
                    },
                )
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf("plain" to "普通", "fast" to "快充", "fastest" to "最快").forEach { (key, label) ->
                        OutlinedButton(
                            onClick = { actions.onEdit { it.copy(chargeMode = key) } },
                            modifier = Modifier.weight(1f),
                        ) { Text(label) }
                    }
                }
            }
            item {
                SegmentedSwitchItem(
                    title = "温控保护",
                    summary = "温度过高时自动降速充电",
                    checked = settings.thermalGuard,
                    onCheckedChange = { on -> actions.onEdit { it.copy(thermalGuard = on) } },
                )
            }
            if (settings.thermalGuard) {
                item {
                    StepperItem(
                        title = "温控",
                        value = settings.thermalLimit,
                        unit = "°C",
                        range = 40..55,
                        onChange = { v -> actions.onEdit { it.copy(thermalLimit = v) } },
                    )
                }
            }
        }

        // ---- 显示 ----
        if (has(Feature.Brightness)) SegmentedColumn(title = "显示") {
            item {
                SegmentedSwitchItem(
                    title = "深色模式",
                    summary = "Skyward Recovery 界面用深色",
                    checked = settings.dark,
                    onCheckedChange = { on -> actions.onEdit { it.copy(dark = on) } },
                )
            }
            item {
                // 亮度是连续量，用滑块。值直接存 0..1 的浮点，和文件里的
                // brightness 一致，不做百分数换算。
                SliderItem(
                    title = "亮度",
                    value = settings.brightness,
                    range = 0.1f..1f,
                    onChange = { v -> actions.onEdit { it.copy(brightness = v) } },
                )
            }
            item {
                // 灭屏不是连续秒数：Skyward 那边是七个固定档（15 秒到 10 分钟，
                // 加一个「不灭屏」）。按档给，滑块停不到 recovery 不认的值上。
                val steps = listOf(15L to "15 秒", 30L to "30 秒", 60L to "1 分钟",
                    120L to "2 分钟", 300L to "5 分钟", 600L to "10 分钟", 0L to "不灭屏")
                var expanded by remember { mutableStateOf(false) }
                val current = steps.firstOrNull { it.first == settings.screenOff } ?: steps[2]
                Box {
                    SegmentedListItem(
                        headlineContent = { Text("自动灭屏") },
                        trailingContent = {
                            Text(
                                text = current.second,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        },
                        onClick = { expanded = true },
                    )
                    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        steps.forEach { (secs, label) ->
                            DropdownMenuItem(
                                text = { Text(label) },
                                onClick = {
                                    actions.onEdit { it.copy(screenOff = secs) }
                                    expanded = false
                                },
                            )
                        }
                    }
                }
            }
            if (has(Feature.FileTransfer)) {
                item {
                    SegmentedSwitchItem(
                        title = "MTP",
                        summary = "插上电脑时把内部存储给它",
                        checked = settings.fileTransfer,
                        onCheckedChange = { on -> actions.onEdit { it.copy(fileTransfer = on) } },
                    )
                }
            }
            if (has(Feature.Vibration)) {
                item {
                    SegmentedSwitchItem(
                        title = "振动",
                        summary = "按键时振动",
                        checked = settings.vibrate,
                        onCheckedChange = { on -> actions.onEdit { it.copy(vibrate = on) } },
                    )
                }
            }
            if (settings.vibrate && has(Feature.Vibration)) {
                item {
                    SliderItem(
                        title = "振动强度",
                        value = settings.vibration,
                        range = 0f..1f,
                        onChange = { v -> actions.onEdit { it.copy(vibration = v) } },
                    )
                }
            }
        }

        // ---- 语言 ----
        if (has(Feature.Language)) SegmentedColumn(title = "语言") {
            item {
                // 只有三种，照 build.rs 里 Lang::ALL 的顺序；null 是跟随系统。
                val options = listOf(
                    null to "跟随系统",
                    "zh-Hans" to "简体中文",
                    "zh-Hant" to "繁體中文",
                    "en" to "English",
                )
                val at = options.indexOfFirst { it.first == settings.language }.coerceAtLeast(0)
                SegmentedDropdownItem(
                    title = "语言",
                    summary = options[at].second,
                    items = options.map { it.second },
                    selectedIndex = at,
                    onItemSelected = { at2 -> actions.onEdit { it.copy(language = options[at2].first) } },
                )
            }
        }

        // ---- 时间 ----
        if (has(Feature.TimeZone)) SegmentedColumn(title = "时间") {
            item {
                SegmentedSwitchItem(
                    title = "跟随系统时区",
                    summary = "关闭后用手动指定的时区",
                    checked = settings.followSystemTimeZone,
                    onCheckedChange = { on -> actions.onEdit { it.copy(followSystemTimeZone = on) } },
                )
            }
            if (!settings.followSystemTimeZone) {
                item {
                    SegmentedListItem(
                        headlineContent = { Text("时区") },
                        supportingContent = { Text(settings.timeZone.ifBlank { "—" }) },
                    )
                }
            }
        }

        // ---- Root ----
        if (has(Feature.AutoRoot)) SegmentedColumn(title = "Root") {
            item {
                // 三个值照 prefs.rs 的 AutoRoot::name()。
                val roots = listOf("none" to "不自动", "kernelsu" to "KernelSU", "magisk" to "Magisk")
                val at = roots.indexOfFirst { it.first == settings.autoRoot }.coerceAtLeast(0)
                SegmentedDropdownItem(
                    title = "自动 Root",
                    summary = roots[at].second,
                    items = roots.map { it.second },
                    selectedIndex = at,
                    onItemSelected = { i -> actions.onEdit { it.copy(autoRoot = roots[i].first) } },
                )
            }
            if (has(Feature.Install)) {
                item {
                    SegmentedSwitchItem(
                        title = "校验签名",
                        summary = "安装时检查刷入包的签名",
                        checked = settings.install.checkSignature,
                        onCheckedChange = { on ->
                            actions.onEdit { it.copy(install = it.install.copy(checkSignature = on)) }
                        },
                    )
                }
                item {
                    SegmentedSwitchItem(
                        title = "保留 Recovery",
                        summary = "刷入后不覆盖原有的 recovery",
                        checked = settings.install.keepRecovery,
                        onCheckedChange = { on ->
                            actions.onEdit { it.copy(install = it.install.copy(keepRecovery = on)) }
                        },
                    )
                }
            }
        }

        // ---- 日志 ----
        if (has(Feature.Logs)) SegmentedColumn(title = "日志") {
            item {
                val places = listOf("temporary" to "临时目录", "storage" to "内部存储")
                val at = places.indexOfFirst { it.first == settings.logs.to }.coerceAtLeast(0)
                SegmentedDropdownItem(
                    title = "日志存放",
                    summary = places[at].second,
                    items = places.map { it.second },
                    selectedIndex = at,
                    onItemSelected = { i -> actions.onEdit { it.copy(logs = it.logs.copy(to = places[i].first)) } },
                )
            }
            item {
                SegmentedSwitchItem(
                    title = "Recovery 日志",
                    summary = "收 recovery 自己的日志",
                    checked = "recovery" in settings.logs.kinds,
                    onCheckedChange = { on ->
                        actions.onEdit { it.copy(logs = it.logs.copy(kinds = it.logs.kinds.toggle("recovery", on))) }
                    },
                )
            }
            item {
                SegmentedSwitchItem(
                    title = "内核日志",
                    summary = "收 dmesg",
                    checked = "kernel" in settings.logs.kinds,
                    onCheckedChange = { on ->
                        actions.onEdit { it.copy(logs = it.logs.copy(kinds = it.logs.kinds.toggle("kernel", on))) }
                    },
                )
            }
        }

        // ---- 网络 ----
        if (has(Feature.WlanStatic)) SegmentedColumn(title = "静态 IP") {
            val wlan: SkywardSettings.StaticV4? = settings.wlanStatic
            if (wlan == null) {
                item {
                    SegmentedListItem(
                        headlineContent = { Text("当前用 DHCP") },
                        supportingContent = { Text("点一下手动指定地址") },
                        onClick = { showWlan = !showWlan },
                    )
                }
            } else {
                item {
                    SegmentedListItem(
                        headlineContent = { Text(wlan.address.ifBlank { "—" }) },
                        supportingContent = { Text("地址") },
                    )
                }
                item {
                    SegmentedListItem(
                        headlineContent = { Text(wlan.gateway.ifBlank { "—" }) },
                        supportingContent = { Text("网关") },
                        onClick = { showWlan = true },
                    )
                }
            }
            item {
                // 展开/收起用动画：直接出现的话下面一整块会「跳」一下。
                AnimatedVisibility(
                    visible = showWlan,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut(),
                ) {
                    WlanStaticEditor(initial = wlan, onApply = { v ->
                        actions.onEdit { it.copy(wlanStatic = v) }
                        showWlan = false
                    })
                }
            }
        }

        // ---- 备份 ----
        // parts 放在外面：下面的 forEach 要在 item 之外展开成多条。
        val backupParts = listOf("boot", "system", "data", "media", "modem")
        if (has(Feature.Backup)) SegmentedColumn(title = "配置备份") {
            item {
                val places = listOf("storage" to "内部存储", "usb_drive" to "U 盘")
                val at = places.indexOfFirst { it.first == settings.backup.to }.coerceAtLeast(0)
                SegmentedDropdownItem(
                    title = "备份到",
                    summary = places[at].second,
                    items = places.map { it.second },
                    selectedIndex = at,
                    onItemSelected = { i -> actions.onEdit { it.copy(backup = it.backup.copy(to = places[i].first)) } },
                )
            }
            backupParts.forEach { part ->
                item {
                    SegmentedSwitchItem(
                        title = part,
                        checked = part in settings.backup.parts,
                        onCheckedChange = { on ->
                            actions.onEdit { it.copy(backup = it.backup.copy(parts = it.backup.parts.toggle(part, on))) }
                        },
                    )
                }
            }
            item {
                SegmentedSwitchItem(
                    title = "压缩",
                    summary = "备份时压缩镜像",
                    checked = settings.backup.compress,
                    onCheckedChange = { on -> actions.onEdit { it.copy(backup = it.backup.copy(compress = on)) } },
                )
            }
            item {
                SegmentedSwitchItem(
                    title = "校验",
                    summary = "备份后核对一遍",
                    checked = settings.backup.verify,
                    onCheckedChange = { on -> actions.onEdit { it.copy(backup = it.backup.copy(verify = on)) } },
                )
            }
        }

        state.message?.let { msg ->
            Text(
                text = msg,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }

        Spacer(Modifier.height(8.dp))
        if (state.device != null) {
            Button(
                onClick = actions.onSave,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("保存到 Skyward") }
        }
        Spacer(Modifier.height(bottomInnerPadding + 24.dp))
    }
}

private fun chargeModeLabel(mode: String): String = when (mode) {
    "plain" -> "普通"
    "fast" -> "快充"
    "fastest" -> "最快"
    else -> mode
}

/**
 * 一条滑块。
 *
 * 拖的时候只动本地状态，松手才写回：每动一像素都写一次会让整页重组，
 * 滑起来发涩。
 */
@Composable
private fun SliderItem(
    title: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit,
) {
    var dragging by remember(value) { mutableStateOf(value) }
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = "${(dragging * 100).roundToInt()}%",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
            )
        }
        Slider(
            value = dragging,
            onValueChange = { dragging = it },
            onValueChangeFinished = { onChange(dragging) },
            valueRange = range,
        )
    }
}

@Composable
private fun StepperItem(
    title: String,
    value: Int,
    unit: String,
    range: IntRange,
    step: Int = 1,
    onChange: (Int) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = "$value$unit",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { onChange((value - step).coerceIn(range.first, range.last)) },
            ) { Text("−") }
            OutlinedButton(
                onClick = { onChange((value + step).coerceIn(range.first, range.last)) },
            ) { Text("+") }
        }
    }
}

/**
 * 手动指定 IPv4（Material 版）。
 *
 * 和 Miuix 版逻辑一样，只是控件换成 Material 的——两套界面不共用组件。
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

    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
        OutlinedTextField(value = address, onValueChange = { address = it },
            label = { Text("地址") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(value = mask, onValueChange = { mask = it },
            label = { Text("掩码") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(value = gateway, onValueChange = { gateway = it },
            label = { Text("网关") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(value = dns, onValueChange = { dns = it },
            label = { Text("DNS（可空）") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { onApply(null) }, modifier = Modifier.weight(1f)) {
                Text("用 DHCP")
            }
            Button(
                onClick = {
                    val addr = address.trim()
                    if (addr.isEmpty()) onApply(null) else onApply(
                        SkywardSettings.StaticV4(addr, mask.trim().ifBlank { "255.255.255.0" }, gateway.trim(), dns.trim())
                    )
                },
                modifier = Modifier.weight(1f),
            ) { Text("应用") }
        }
    }
}
