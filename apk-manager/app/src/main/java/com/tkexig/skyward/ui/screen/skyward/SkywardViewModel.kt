package com.tkexig.skyward.ui.screen.skyward

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tkexig.skyward.appContext
import com.tkexig.skyward.data.log.AppLog
import com.tkexig.skyward.data.skyward.SkywardDevice
import com.tkexig.skyward.data.skyward.SkywardDevices
import com.tkexig.skyward.data.skyward.SkywardConfig
import com.tkexig.skyward.data.skyward.SkywardRead
import com.tkexig.skyward.data.skyward.SkywardSettings
import com.tkexig.skyward.ui.util.rootAvailable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Skyward 自己那份 settings.json 的读写。
 *
 * 配置在 /metadata/skyward/settings.json，由 Skyward 用 serde 序列化。那边
 * 的 `Settings` 整个结构体带 `#[serde(default)]`，缺字段不会读不出来；但写
 * 回去时仍然把每个字段都带上（encodeDefaults），这样文件是完整的一份，人也
 * 看得懂。
 */
data class SkywardUiState(
    val loading: Boolean = true,
    val hasRoot: Boolean = false,
    val exists: Boolean = false,
    val settings: SkywardSettings? = null,
    val error: String? = null,
    /** 刚导入但还没写回去的内容，用来先让用户看一眼再决定。 */
    val message: String? = null,
    /** 这台机器是哪一个；认不出来就是 null。 */
    val device: SkywardDevice? = null,
    /** 所有已知机型，用来在认不出来时说一句「只有这些」。 */
    val knownDevices: List<SkywardDevice> = emptyList(),
    /** 这台机器的代号，认不出机型时显示，方便用户报适配。 */
    val codenameOfThisDevice: String = "",
    /**
     * 按代号自动认出来的机型，和用户选的那台无关。
     *
     * 「自动」那一行要显示这台机器的**机型名**（REDMI K90），不是代号
     * （annibale）：代号是给机器看的，用户在页面上认的是机型。
     */
    val detectedDevice: SkywardDevice? = null,
    /**
     * 机型是不是跟着代号自动认的。
     *
     * 下拉框的选中项要用它来判断，不能拿「当前机型和自动认出来的那台代号
     * 一样」去推：用户手动选了本机那一项时两者本来就一样，会被误判成自动，
     * 于是下拉框永远停在「自动」，看起来像选择没生效。
     */
    val deviceIsAutomatic: Boolean = true,
)

class SkywardViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(SkywardUiState())
    val uiState: StateFlow<SkywardUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(loading = true, error = null) }
            // 机型不依赖 root，先认出来，读配置失败时也能显示是哪个机型。
            // 用户选过就用他选的，没选过才按代号自动认。
            val saved = withContext(Dispatchers.IO) { SkywardDevices.savedCodename(appContext) }
            val known = withContext(Dispatchers.IO) { SkywardDevices.all(appContext) }
            val detected = withContext(Dispatchers.IO) { SkywardDevices.current(appContext) }
            // 存下来的代号对不上任何机型时（老版本存过别名、或者机型文件被
            // 删了），退回自动识别的结果。不退回的话页面会说「未适配」，而
            // 这台机器其实认得好好的。
            val picked = if (saved.isBlank()) null else known.firstOrNull { it.answersTo(saved) }
            val device = picked ?: detected
            _uiState.update {
                it.copy(
                    device = device,
                    knownDevices = known,
                    detectedDevice = detected,
                    deviceIsAutomatic = picked == null,
                    codenameOfThisDevice = SkywardDevices.deviceCodename(),
                )
            }
            val hasRoot = withContext(Dispatchers.IO) { rootAvailable() }
            if (!hasRoot) {
                _uiState.update {
                    it.copy(loading = false, hasRoot = false, error = "没有 root，读不到 Skyward 的配置。")
                }
                return@launch
            }
            AppLog.i("刷新 Skyward 配置（root=$hasRoot，机型=${device?.codename ?: "未适配"}）")
            val read = withContext(Dispatchers.IO) { SkywardConfig.read() }
            _uiState.update {
                when (read) {
                    is SkywardRead.Loaded -> {
                        AppLog.i("界面用文件里的值：screen_off=${read.settings.screenOff} thermal_limit=${read.settings.thermalLimit}")
                        it.copy(
                            loading = false,
                            hasRoot = true,
                            exists = true,
                            settings = read.settings,
                            error = null,
                        )
                    }

                    SkywardRead.Missing -> it.copy(
                        loading = false,
                        hasRoot = true,
                        exists = false,
                        settings = SkywardSettings(),
                        error = null,
                        message = "还没有配置文件，下面是 Skyward 的默认值",
                    )

                    // 读失败时把原因摆出来：界面上是默认值，但用户得知道那不是
                    // 他的配置。直接保存会覆盖原文件。
                    is SkywardRead.Failed -> {
                        AppLog.w("界面用默认值：${read.reason}")
                        it.copy(
                            loading = false,
                            hasRoot = true,
                            exists = true,
                            settings = SkywardSettings(),
                            error = read.reason + "。现在显示的是默认值，直接保存会覆盖原文件。",
                        )
                    }
                }
            }
        }
    }

    /** 改一个字段。界面上的每次调整都走这里，再点保存才落盘。 */
    /**
     * 手动指定机型。
     *
     * 传 null 回到自动识别的结果。只影响界面显示哪些项，不动配置文件——
     * 配置项是同一份，换机型只是换个视角。
     */
    fun selectDevice(device: SkywardDevice?) {
        // 记住这次选择：下次打开还是这台机器。传 null 是「自动」，存空串。
        SkywardDevices.saveCodename(appContext, device?.codename.orEmpty())
        AppLog.i("机型改为 ${device?.name ?: "自动"}（${device?.codename ?: "按代号识别"}）")
        _uiState.update {
            it.copy(
                device = device ?: it.detectedDevice,
                deviceIsAutomatic = device == null,
            )
        }
    }

    fun edit(transform: (SkywardSettings) -> SkywardSettings) {
        _uiState.update { state ->
            val current = state.settings ?: return@update state
            state.copy(settings = transform(current), message = null)
        }
    }

    fun save() {
        val settings = _uiState.value.settings ?: return
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { SkywardConfig.write(settings) }
            _uiState.update { state ->
                result.fold(
                    onSuccess = { state.copy(message = "已写入 Skyward 配置") },
                    onFailure = { e -> state.copy(error = e.message ?: "写入失败") },
                )
            }
        }
    }

    /** 导出成 JSON 文本，交给调用方去分享或存文件。 */
    suspend fun exportJson(): String = withContext(Dispatchers.IO) {
        val settings = _uiState.value.settings
        when {
            settings != null -> SkywardSettings.json.encodeToString(SkywardSettings.serializer(), settings)
            else -> SkywardConfig.exportJson().orEmpty()
        }
    }

    fun clearMessage() {
        _uiState.update { it.copy(message = null, error = null) }
    }
}
