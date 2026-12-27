package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AutomationMode
import com.example.data.BidnexDatabase
import com.example.data.BidnexRepository
import com.example.data.BrowserProfileEntity
import com.example.data.CountryPreset
import com.example.data.DevicePreset
import com.example.data.ProfileCatalog
import com.example.data.ProxyStatus
import com.example.data.PublicProxyItem
import com.example.data.QaReportEntity
import com.example.data.VpnServerEntity
import com.example.engine.DeviceTelemetryProvider
import com.example.engine.FingerprintCheckResult
import com.example.engine.NetworkQaEngine
import com.example.engine.PhoneTelemetry
import com.example.engine.ProfileCookieVault
import com.example.engine.ProxyCheckResult
import com.example.engine.UpstreamProxyConfig
import com.example.engine.WebViewProxyManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.util.concurrent.atomic.AtomicInteger

data class LiveProfileCardStatus(
    val profileId: Long,
    val profileName: String,
    val flagEmoji: String,
    val state: String, // "QUEUED", "RUNNING", "OK", "FAIL"
    val detail: String,
    val httpStatus: Int = 0,
    val responseTimeMs: Long = 0L
)

data class BrowserCommand(
    val id: Long = System.currentTimeMillis(),
    val action: String, // "BACK", "FORWARD", "RELOAD", "LOAD_URL", "SCROLL_QA", "PAGE_QA"
    val payload: String = ""
)

data class PageQaSnapshot(
    val url: String = "",
    val title: String = "",
    val linksCount: Int = 0,
    val imagesCount: Int = 0,
    val formsCount: Int = 0,
    val wordCount: Int = 0,
    val cookiesCount: Int = 0,
    val scrollHeight: Int = 0,
    val blockedTrackers: Int = 0,
    val checkedAt: Long = 0L
)

data class BidnexUiState(
    val telemetry: PhoneTelemetry = PhoneTelemetry(),
    val globalTargetUrl: String = "https://www.whatismyip.com",
    val selectedMode: AutomationMode = AutomationMode.QUICK_CHECK,
    val concurrentChecks: Int = 5,
    val pageTimeoutSec: Int = 20,
    val failRetry: Int = 1,
    val scheduleIntervalMin: Int = 15,
    val qaRounds: Int = 8,
    val qaRoundIntervalMin: Int = 0,
    val qaRunning: Boolean = false,
    val qaPaused: Boolean = false,
    val qaCurrentRound: Int = 0,
    val qaCurrentProfileIndex: Int = 0,
    val qaTotalProfilesInRun: Int = 0,
    val qaActiveProfileLabel: String = "",
    val qaActiveProfileForPreview: BrowserProfileEntity? = null,
    val qaProgress: Float = 0f,
    val qaLatestReport: QaReportEntity? = null,
    val qaLivePreviewUrl: String = "",
    val autoEngineConcurrency: Int = 1,
    val autoEngineRunning: Boolean = false,
    val autoEnginePaused: Boolean = false,
    val autoEngineProgress: Float = 0f,
    val liveProfileCards: List<LiveProfileCardStatus> = emptyList(),
    val openTabProfileIds: List<Long> = emptyList(),
    val activeTabProfileId: Long? = null,
    val tabUrls: Map<Long, String> = emptyMap(),
    val browserCommand: BrowserCommand? = null,
    val browserProxyStatus: String = "Direct Connection",
    val browserProxyActive: Boolean = false,
    val browserProxyBinding: Boolean = false,
    val browserProxyError: String? = null,
    val blockedTrackersCount: Int = 0,
    val activePageQa: PageQaSnapshot? = null,
    val publicProxies: List<PublicProxyItem> = emptyList(),
    val isLoadingPublicProxies: Boolean = false,
    val publicProxyError: String? = null,
    val selectedPrivacyProfileId: Long? = null,
    val webRtcProtection: Boolean = true,
    val trackerProtection: Boolean = true,
    val canvasNoiseMode: Boolean = true,
    val adsCountMode: Boolean = true,
    val isTestingFingerprint: Boolean = false,
    val fingerprintResult: FingerprintCheckResult? = null,
    val inlineProxyTestResult: ProxyCheckResult? = null,
    val isTestingInlineProxy: Boolean = false,
    val statusMessage: String? = null
) {
    val securityScore: Int
        get() {
            var score = 52
            if (webRtcProtection) score += 14
            if (trackerProtection) score += 14
            if (canvasNoiseMode) score += 12
            if (adsCountMode) score += 8
            return score.coerceIn(0, 100)
        }
}

class BidnexViewModel(application: Application) : AndroidViewModel(application) {
    private val db = BidnexDatabase.getInstance(application)
    private val repository = BidnexRepository(db.bidnexDao())
    private val telemetryProvider = DeviceTelemetryProvider(application)
    private val qaEngine = NetworkQaEngine()
    val cookieVault = ProfileCookieVault(application)

    val profiles: StateFlow<List<BrowserProfileEntity>> = repository.profiles
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val reports: StateFlow<List<QaReportEntity>> = repository.reports
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val vpnServers: StateFlow<List<VpnServerEntity>> = repository.vpnServers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _uiState = MutableStateFlow(BidnexUiState(telemetry = telemetryProvider.snapshot()))
    val uiState: StateFlow<BidnexUiState> = _uiState.asStateFlow()

    private var qaJob: Job? = null
    private var autoEngineJob: Job? = null

    init {
        viewModelScope.launch {
            while (isActive) {
                _uiState.update { it.copy(telemetry = telemetryProvider.snapshot()) }
                delay(6000)
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        qaJob?.cancel()
        autoEngineJob?.cancel()
        WebViewProxyManager.shutdown()
    }

    /**
     * Resolves the real upstream proxy for a profile:
     * 1) Profile's own proxy if configured
     * 2) Connected global VPN/Proxy server from VPN Center if any
     * 3) null (Direct connection)
     */
    fun resolveEffectiveProxy(profile: BrowserProfileEntity?): UpstreamProxyConfig? {
        if (profile != null && profile.proxyHost.isNotBlank() && profile.proxyPort in 1..65535) {
            return UpstreamProxyConfig(
                host = profile.proxyHost,
                port = profile.proxyPort,
                protocol = profile.proxyProtocol.ifBlank { "HTTP" },
                username = profile.proxyUser,
                password = profile.proxyPass
            )
        }
        val activeVpn = vpnServers.value.firstOrNull { it.isConnected }
        if (activeVpn != null && activeVpn.host.isNotBlank() && activeVpn.port in 1..65535) {
            return UpstreamProxyConfig(
                host = activeVpn.host,
                port = activeVpn.port,
                protocol = activeVpn.protocol.ifBlank { "HTTP" }
            )
        }
        return null
    }

    suspend fun bindWebViewProxyForProfile(profile: BrowserProfileEntity?): Boolean {
        val effective = resolveEffectiveProxy(profile)
        _uiState.update { it.copy(browserProxyBinding = true, browserProxyError = null) }
        val result = WebViewProxyManager.applyProxy(effective)
        _uiState.update {
            it.copy(
                browserProxyBinding = false,
                browserProxyActive = result.isProxied,
                browserProxyStatus = result.summary,
                browserProxyError = result.error
            )
        }
        return result.applied
    }

    fun incrementBlockedTrackers() {
        _uiState.update { it.copy(blockedTrackersCount = it.blockedTrackersCount + 1) }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    fun showMessage(msg: String) {
        _uiState.update { it.copy(statusMessage = msg) }
    }

    fun refreshTelemetry() {
        _uiState.update {
            it.copy(
                telemetry = telemetryProvider.snapshot(),
                statusMessage = "Phone system telemetry refreshed"
            )
        }
    }

    fun updateGlobalTargetUrl(url: String) {
        _uiState.update { it.copy(globalTargetUrl = url) }
    }

    // --- Profile Management ---

    fun createSingleProfile(
        name: String,
        proxyInput: String,
        proxyProtocol: String,
        country: CountryPreset,
        device: DevicePreset,
        targetUrl: String = _uiState.value.globalTargetUrl
    ) {
        viewModelScope.launch {
            val nextIdx = profiles.value.size + 1
            val normalizedUrl = qaEngine.normalizeUrl(targetUrl)
            val entity = ProfileCatalog.createRandomProfile(
                index = nextIdx,
                customName = name.ifBlank { "Profile $nextIdx" },
                country = country,
                device = device,
                proxyInput = proxyInput,
                proxyProtocol = proxyProtocol,
                targetUrl = normalizedUrl
            )
            val id = repository.addProfile(entity)
            val created = entity.copy(id = id)
            ensureTabRegistered(created)
            _uiState.update {
                it.copy(
                    inlineProxyTestResult = null,
                    statusMessage = "${created.name} created"
                )
            }
            if (created.proxyHost.isNotBlank()) {
                testProfileProxy(created)
            }
        }
    }

    fun updateProfileDetails(
        existing: BrowserProfileEntity,
        name: String,
        proxyInput: String,
        proxyProtocol: String,
        country: CountryPreset,
        device: DevicePreset,
        targetUrl: String
    ) {
        viewModelScope.launch {
            val parsed = ProfileCatalog.parseProxyString(proxyInput, proxyProtocol)
            val normalizedTarget = qaEngine.normalizeUrl(targetUrl)
            val updated = existing.copy(
                name = name.ifBlank { existing.name },
                countryCode = country.code,
                countryName = country.name,
                flagEmoji = country.flag,
                language = country.language,
                timezone = country.timezone,
                deviceModel = device.model,
                androidVersion = device.androidVersion,
                ramGb = device.ramGb,
                screenResolution = device.screen,
                userAgent = device.buildUserAgent(),
                proxyRaw = parsed?.raw ?: "",
                proxyProtocol = parsed?.protocol ?: proxyProtocol,
                proxyHost = parsed?.host ?: "",
                proxyPort = parsed?.port ?: 0,
                proxyUser = parsed?.user ?: "",
                proxyPass = parsed?.pass ?: "",
                proxyStatus = if (parsed != null) ProxyStatus.TESTING else ProxyStatus.DIRECT,
                proxyError = "",
                lastIp = if (parsed != null) "Checking..." else "Direct",
                lastLatencyMs = 0,
                targetUrl = normalizedTarget
            )
            repository.updateProfile(updated)
            _uiState.update {
                it.copy(
                    inlineProxyTestResult = null,
                    statusMessage = "${updated.name} updated"
                )
            }
            if (updated.proxyHost.isNotBlank()) {
                testProfileProxy(updated)
            }
        }
    }

    fun createMultipleProfiles(count: Int) {
        val safeCount = count.coerceIn(1, 50)
        viewModelScope.launch {
            val existing = profiles.value.size
            val target = qaEngine.normalizeUrl(_uiState.value.globalTargetUrl)
            val batch = (1..safeCount).map { offset ->
                val idx = existing + offset
                ProfileCatalog.createRandomProfile(
                    index = idx,
                    country = ProfileCatalog.countries[(idx - 1) % ProfileCatalog.countries.size],
                    device = ProfileCatalog.devices[(idx - 1) % ProfileCatalog.devices.size],
                    targetUrl = target
                )
            }
            repository.addProfiles(batch)
            _uiState.update { it.copy(statusMessage = "$safeCount profiles created") }
        }
    }

    fun importBulkProxies(rawLines: String, defaultProtocol: String = "HTTP", createNewIfNeeded: Boolean = true) {
        viewModelScope.launch {
            val parsedList = rawLines.lineSequence()
                .mapNotNull { ProfileCatalog.parseProxyString(it, defaultProtocol) }
                .take(50)
                .toList()
            if (parsedList.isEmpty()) {
                showMessage("No valid proxies found (use host:port, host:port:user:pass, or socks5://host:port)")
                return@launch
            }
            val currentProfiles = repository.getProfilesOnce()
            val updatedProfiles = mutableListOf<BrowserProfileEntity>()
            parsedList.forEachIndexed { idx, parsed ->
                if (idx < currentProfiles.size) {
                    val existing = currentProfiles[idx]
                    val updated = existing.copy(
                        proxyRaw = parsed.raw,
                        proxyProtocol = parsed.protocol,
                        proxyHost = parsed.host,
                        proxyPort = parsed.port,
                        proxyUser = parsed.user,
                        proxyPass = parsed.pass,
                        proxyStatus = ProxyStatus.TESTING,
                        proxyError = "",
                        lastIp = "Checking..."
                    )
                    repository.updateProfile(updated)
                    updatedProfiles.add(updated)
                } else if (createNewIfNeeded) {
                    val number = currentProfiles.size + (idx - currentProfiles.size) + 1
                    val rawStr = buildString {
                        append(parsed.protocol.lowercase()).append("://")
                        if (parsed.user.isNotBlank()) {
                            append(parsed.user).append(":").append(parsed.pass).append("@")
                        }
                        append(parsed.host).append(":").append(parsed.port)
                    }
                    val created = ProfileCatalog.createRandomProfile(
                        index = number,
                        proxyInput = rawStr,
                        proxyProtocol = parsed.protocol,
                        targetUrl = qaEngine.normalizeUrl(_uiState.value.globalTargetUrl)
                    )
                    val newId = repository.addProfile(created)
                    updatedProfiles.add(created.copy(id = newId))
                }
            }
            showMessage("Assigned ${updatedProfiles.size} proxies — verifying live exit IPs...")
            updatedProfiles.forEach { profile ->
                launch { testProfileProxy(profile) }
            }
        }
    }

    fun testInlineProxy(proxyInput: String, defaultProtocol: String = "HTTP") {
        viewModelScope.launch {
            val parsed = ProfileCatalog.parseProxyString(proxyInput, defaultProtocol)
            _uiState.update { it.copy(isTestingInlineProxy = true, inlineProxyTestResult = null) }
            val result = if (parsed != null) {
                qaEngine.testProxyConnection(
                    host = parsed.host,
                    port = parsed.port,
                    protocol = parsed.protocol,
                    user = parsed.user,
                    pass = parsed.pass
                )
            } else {
                qaEngine.checkDirectPublicIp()
            }
            _uiState.update {
                it.copy(
                    isTestingInlineProxy = false,
                    inlineProxyTestResult = result
                )
            }
        }
    }

    fun clearInlineProxyTest() {
        _uiState.update { it.copy(inlineProxyTestResult = null, isTestingInlineProxy = false) }
    }

    fun testProfileProxy(profile: BrowserProfileEntity) {
        viewModelScope.launch {
            repository.updateProfile(profile.copy(proxyStatus = ProxyStatus.TESTING, proxyError = ""))
            val res = if (profile.proxyHost.isNotBlank() && profile.proxyPort > 0) {
                qaEngine.testProxyConnection(
                    host = profile.proxyHost,
                    port = profile.proxyPort,
                    protocol = profile.proxyProtocol,
                    user = profile.proxyUser,
                    pass = profile.proxyPass
                )
            } else {
                qaEngine.checkDirectPublicIp()
            }
            val newStatus = when {
                profile.proxyHost.isBlank() -> ProxyStatus.DIRECT
                res.isLive -> ProxyStatus.LIVE
                else -> ProxyStatus.DEAD
            }
            repository.updateProfile(
                profile.copy(
                    proxyStatus = newStatus,
                    proxyError = if (res.isLive) "" else res.detail,
                    lastIp = res.resolvedIp,
                    lastLatencyMs = res.latencyMs
                )
            )
            if (profile.proxyHost.isNotBlank()) {
                showMessage(
                    if (res.isLive) "${profile.name}: LIVE (${res.resolvedIp}, ${res.latencyMs}ms)"
                    else "${profile.name}: DEAD (${res.detail})"
                )
            }
        }
    }

    fun toggleProfileAutoEnabled(profile: BrowserProfileEntity, enabled: Boolean) {
        viewModelScope.launch {
            repository.updateProfile(profile.copy(autoEnabled = enabled))
        }
    }

    fun toggleProfileBatchSelected(profile: BrowserProfileEntity, selected: Boolean) {
        viewModelScope.launch {
            repository.updateProfile(profile.copy(isSelectedForBatch = selected))
        }
    }

    fun deleteProfile(profile: BrowserProfileEntity) {
        viewModelScope.launch {
            cookieVault.clearProfileVault(
                profileId = profile.id,
                clearLiveManager = _uiState.value.activeTabProfileId == profile.id
            )
            repository.deleteProfile(profile.id)
            _uiState.update { state ->
                val remaining = state.openTabProfileIds.filterNot { it == profile.id }
                state.copy(
                    openTabProfileIds = remaining,
                    activeTabProfileId = if (state.activeTabProfileId == profile.id) remaining.firstOrNull() else state.activeTabProfileId,
                    statusMessage = "${profile.name} deleted"
                )
            }
        }
    }

    fun openTargetLinkInAllProfiles(urlInput: String) {
        val url = qaEngine.normalizeUrl(urlInput)
        viewModelScope.launch {
            val current = repository.getProfilesOnce()
            if (current.isEmpty()) {
                val created = ProfileCatalog.createRandomProfile(index = 1, targetUrl = url)
                val id = repository.addProfile(created)
                _uiState.update {
                    it.copy(
                        globalTargetUrl = url,
                        openTabProfileIds = listOf(id),
                        activeTabProfileId = id,
                        tabUrls = mapOf(id to url),
                        statusMessage = "Created Profile 1 and opened $url"
                    )
                }
            } else {
                repository.updateAllTargetUrls(url)
                val ids = current.take(50).map { it.id }
                val urlMap = ids.associateWith { url }
                _uiState.update {
                    it.copy(
                        globalTargetUrl = url,
                        openTabProfileIds = ids,
                        activeTabProfileId = ids.first(),
                        tabUrls = urlMap,
                        statusMessage = "Loaded target URL in ${ids.size} profile tabs"
                    )
                }
            }
        }
    }

    suspend fun exportProfilesJson(): String = repository.exportProfilesJson()

    fun importProfilesJson(rawJson: String) {
        viewModelScope.launch {
            val res = repository.importProfilesJson(rawJson)
            res.onSuccess { count ->
                showMessage("Imported $count profiles successfully")
            }.onFailure { err ->
                showMessage("Import failed: ${err.message?.take(60) ?: "invalid JSON"}")
            }
        }
    }

    // --- Browser Multi-Tab ---

    private fun ensureTabRegistered(profile: BrowserProfileEntity) {
        _uiState.update { state ->
            val updatedTabs = if (profile.id in state.openTabProfileIds) {
                state.openTabProfileIds
            } else {
                state.openTabProfileIds + profile.id
            }
            val updatedUrls = state.tabUrls.toMutableMap().apply {
                putIfAbsent(profile.id, profile.targetUrl.ifBlank { state.globalTargetUrl })
            }
            state.copy(
                openTabProfileIds = updatedTabs,
                activeTabProfileId = state.activeTabProfileId ?: profile.id,
                tabUrls = updatedUrls
            )
        }
    }

    fun openProfileInBrowser(profile: BrowserProfileEntity, customUrl: String? = null) {
        val target = customUrl?.let { qaEngine.normalizeUrl(it) }
            ?: profile.targetUrl.ifBlank { _uiState.value.globalTargetUrl }
        _uiState.update { state ->
            val tabs = if (profile.id in state.openTabProfileIds) {
                state.openTabProfileIds
            } else {
                state.openTabProfileIds + profile.id
            }
            state.copy(
                openTabProfileIds = tabs,
                activeTabProfileId = profile.id,
                tabUrls = state.tabUrls + (profile.id to target)
            )
        }
    }

    fun selectBrowserTab(profileId: Long) {
        _uiState.update { state ->
            state.copy(activeTabProfileId = profileId)
        }
    }

    fun closeBrowserTab(profileId: Long) {
        viewModelScope.launch {
            val currentUrl = _uiState.value.tabUrls[profileId]
            if (currentUrl != null) {
                cookieVault.saveDomainCookie(profileId, currentUrl)
            }
            _uiState.update { state ->
                val updated = state.openTabProfileIds.filterNot { it == profileId }
                val nextActive = if (state.activeTabProfileId == profileId) updated.firstOrNull() else state.activeTabProfileId
                state.copy(
                    openTabProfileIds = updated,
                    activeTabProfileId = nextActive
                )
            }
        }
    }

    fun navigateBrowserUrl(urlRaw: String) {
        val url = qaEngine.normalizeUrl(urlRaw)
        val activeId = _uiState.value.activeTabProfileId
        _uiState.update { state ->
            val updatedMap = if (activeId != null) state.tabUrls + (activeId to url) else state.tabUrls
            state.copy(
                globalTargetUrl = url,
                tabUrls = updatedMap,
                browserCommand = BrowserCommand(action = "LOAD_URL", payload = url)
            )
        }
    }

    fun sendBrowserCommand(action: String, payload: String = "") {
        _uiState.update { it.copy(browserCommand = BrowserCommand(action = action, payload = payload)) }
    }

    fun onBrowserPageFinished(profileId: Long?, url: String) {
        if (profileId != null) {
            val count = cookieVault.saveDomainCookie(profileId, url)
            _uiState.update { state ->
                state.copy(tabUrls = state.tabUrls + (profileId to url))
            }
            val profile = profiles.value.firstOrNull { it.id == profileId }
            if (profile != null && profile.cookiesCount != count) {
                viewModelScope.launch {
                    repository.updateProfile(profile.copy(cookiesCount = count))
                }
            }
        }
    }

    fun onPageQaResult(snapshot: PageQaSnapshot, profileName: String) {
        _uiState.update { it.copy(activePageQa = snapshot) }
        viewModelScope.launch {
            repository.addReport(
                QaReportEntity(
                    modeName = AutomationMode.BROWSER_QA.name,
                    targetUrl = snapshot.url,
                    profileName = profileName,
                    httpStatus = 200,
                    responseTimeMs = 0L,
                    pageTitle = snapshot.title.ifBlank { snapshot.url },
                    wordCount = snapshot.wordCount,
                    imageCount = snapshot.imagesCount,
                    totalLinks = snapshot.linksCount,
                    brokenLinks = 0,
                    formsCount = snapshot.formsCount,
                    inputsCount = 0,
                    sslValid = snapshot.url.startsWith("https://"),
                    dnsResolvedIp = "",
                    summary = "Page QA • ${snapshot.linksCount} links • ${snapshot.imagesCount} imgs • ${snapshot.formsCount} forms • ${snapshot.cookiesCount} cookies",
                    passed = true
                )
            )
        }
    }

    // --- Automation Settings & QA Cycle ---

    fun selectAutomationMode(mode: AutomationMode) {
        _uiState.update { it.copy(selectedMode = mode) }
    }

    fun setConcurrentChecks(v: Int) = _uiState.update { it.copy(concurrentChecks = v.coerceIn(1, 10)) }
    fun setPageTimeout(v: Int) = _uiState.update { it.copy(pageTimeoutSec = v.coerceIn(5, 60)) }
    fun setFailRetry(v: Int) = _uiState.update { it.copy(failRetry = v.coerceIn(0, 5)) }
    fun setScheduleInterval(v: Int) = _uiState.update { it.copy(scheduleIntervalMin = v.coerceIn(1, 60)) }
    fun setQaRounds(v: Int) = _uiState.update { it.copy(qaRounds = v.coerceIn(1, 20)) }
    fun setQaRoundInterval(v: Int) = _uiState.update { it.copy(qaRoundIntervalMin = v.coerceIn(0, 30)) }

    fun startQaCycle() {
        qaJob?.cancel()
        qaJob = viewModelScope.launch {
            val state = _uiState.value
            val activeProfiles = repository.getProfilesOnce().filter { it.autoEnabled }.ifEmpty {
                listOf(
                    ProfileCatalog.createRandomProfile(
                        index = 1,
                        customName = "Default Profile",
                        targetUrl = state.globalTargetUrl
                    )
                )
            }
            val totalRounds = state.qaRounds.coerceAtLeast(1)
            val totalSteps = (totalRounds * activeProfiles.size).coerceAtLeast(1)
            var completedSteps = 0

            _uiState.update {
                it.copy(
                    qaRunning = true,
                    qaPaused = false,
                    qaCurrentRound = 1,
                    qaCurrentProfileIndex = 1,
                    qaTotalProfilesInRun = activeProfiles.size,
                    qaProgress = 0.02f,
                    qaLivePreviewUrl = qaEngine.normalizeUrl(state.globalTargetUrl)
                )
            }

            for (round in 1..totalRounds) {
                if (!isActive) break
                for ((idx, profile) in activeProfiles.withIndex()) {
                    if (!isActive) break
                    while (_uiState.value.qaPaused && isActive) {
                        delay(250)
                    }
                    val target = qaEngine.normalizeUrl(_uiState.value.globalTargetUrl)
                    val effectiveProxy = resolveEffectiveProxy(profile)

                    if (_uiState.value.selectedMode == AutomationMode.BROWSER_QA) {
                        WebViewProxyManager.applyProxy(effectiveProxy)
                    }

                    _uiState.update {
                        it.copy(
                            qaCurrentRound = round,
                            qaCurrentProfileIndex = idx + 1,
                            qaActiveProfileLabel = "${profile.flagEmoji} ${profile.name} ${profile.flagEmoji}",
                            qaActiveProfileForPreview = profile,
                            qaLivePreviewUrl = target
                        )
                    }

                    val report = qaEngine.runQaCheck(
                        urlRaw = target,
                        mode = _uiState.value.selectedMode,
                        profile = profile,
                        effectiveProxy = effectiveProxy,
                        timeoutSec = _uiState.value.pageTimeoutSec,
                        retries = _uiState.value.failRetry
                    )
                    repository.addReport(report)
                    completedSteps++
                    _uiState.update {
                        it.copy(
                            qaProgress = completedSteps.toFloat() / totalSteps.toFloat(),
                            qaLatestReport = report
                        )
                    }
                    delay(if (_uiState.value.selectedMode == AutomationMode.BROWSER_QA) 1800L else 350L)
                }
                if (round < totalRounds) {
                    val waitMinutes = if (_uiState.value.selectedMode == AutomationMode.SCHEDULED_MONITOR) {
                        _uiState.value.scheduleIntervalMin
                    } else {
                        _uiState.value.qaRoundIntervalMin
                    }
                    if (waitMinutes > 0) {
                        delay(waitMinutes * 60_000L)
                    }
                }
            }
            _uiState.update {
                it.copy(
                    qaRunning = false,
                    qaPaused = false,
                    statusMessage = "QA Cycle finished ($completedSteps checks saved to Reports)"
                )
            }
        }
    }

    fun togglePauseQaCycle() {
        _uiState.update { it.copy(qaPaused = !it.qaPaused) }
    }

    fun stopQaCycle() {
        qaJob?.cancel()
        qaJob = null
        _uiState.update {
            it.copy(
                qaRunning = false,
                qaPaused = false,
                statusMessage = "QA Cycle stopped"
            )
        }
    }

    // --- Auto Engine Master Queue (Respects switches + checkboxes + bounded concurrency) ---

    fun setAutoEngineConcurrency(value: Int) {
        _uiState.update { it.copy(autoEngineConcurrency = value.coerceIn(1, 5)) }
    }

    fun startAutoEngineAll(autoSeedIfEmpty: Boolean = false) {
        autoEngineJob?.cancel()
        autoEngineJob = viewModelScope.launch {
            var current = repository.getProfilesOnce()
            if (current.isEmpty() && autoSeedIfEmpty) {
                val target = qaEngine.normalizeUrl(_uiState.value.globalTargetUrl)
                val seed = (1..3).map { idx ->
                    ProfileCatalog.createRandomProfile(
                        index = idx,
                        country = ProfileCatalog.countries[(idx - 1) % ProfileCatalog.countries.size],
                        device = ProfileCatalog.devices[(idx - 1) % ProfileCatalog.devices.size],
                        targetUrl = target
                    )
                }
                repository.addProfiles(seed)
                current = repository.getProfilesOnce()
            }

            val selectedAndEnabled = current.filter { it.autoEnabled && it.isSelectedForBatch }
            val targetList = selectedAndEnabled.ifEmpty { current.filter { it.autoEnabled } }
            if (targetList.isEmpty()) {
                showMessage("Enable and select at least one profile first")
                return@launch
            }

            val initialCards = targetList.map { p ->
                LiveProfileCardStatus(
                    profileId = p.id,
                    profileName = p.name,
                    flagEmoji = p.flagEmoji,
                    state = "QUEUED",
                    detail = "waiting in queue..."
                )
            }
            _uiState.update {
                it.copy(
                    autoEngineRunning = true,
                    autoEnginePaused = false,
                    autoEngineProgress = 0.04f,
                    liveProfileCards = initialCards
                )
            }

            val semaphore = Semaphore(_uiState.value.autoEngineConcurrency.coerceIn(1, 5))
            val completed = AtomicInteger(0)

            val jobs = targetList.map { profile ->
                async {
                    semaphore.withPermit {
                        if (!isActive) return@withPermit
                        while (_uiState.value.autoEnginePaused && isActive) {
                            delay(250)
                        }
                        val effectiveProxy = resolveEffectiveProxy(profile)
                        val routeLabel = effectiveProxy?.displayLabel() ?: "direct"
                        updateLiveCard(profile.id, "RUNNING", "checking via $routeLabel...")

                        val url = qaEngine.normalizeUrl(profile.targetUrl.ifBlank { _uiState.value.globalTargetUrl })
                        val report = qaEngine.runQaCheck(
                            urlRaw = url,
                            mode = AutomationMode.QUICK_CHECK,
                            profile = profile,
                            effectiveProxy = effectiveProxy,
                            timeoutSec = _uiState.value.pageTimeoutSec,
                            retries = _uiState.value.failRetry
                        )
                        repository.addReport(report)
                        if (report.passed) {
                            updateLiveCard(
                                profileId = profile.id,
                                state = "OK",
                                detail = "OK • HTTP ${report.httpStatus} • ${report.responseTimeMs}ms • $routeLabel",
                                httpStatus = report.httpStatus,
                                responseTimeMs = report.responseTimeMs
                            )
                        } else {
                            updateLiveCard(
                                profileId = profile.id,
                                state = "FAIL",
                                detail = report.summary,
                                httpStatus = report.httpStatus,
                                responseTimeMs = report.responseTimeMs
                            )
                        }
                        val done = completed.incrementAndGet()
                        _uiState.update {
                            it.copy(autoEngineProgress = done.toFloat() / targetList.size.toFloat())
                        }
                    }
                }
            }
            jobs.awaitAll()

            _uiState.update {
                it.copy(
                    autoEngineRunning = false,
                    autoEnginePaused = false,
                    statusMessage = "Auto Engine completed ${targetList.size} profiles"
                )
            }
        }
    }

    private fun updateLiveCard(
        profileId: Long,
        state: String,
        detail: String,
        httpStatus: Int = 0,
        responseTimeMs: Long = 0L
    ) {
        _uiState.update { ui ->
            ui.copy(
                liveProfileCards = ui.liveProfileCards.map { card ->
                    if (card.profileId == profileId) {
                        card.copy(
                            state = state,
                            detail = detail,
                            httpStatus = httpStatus,
                            responseTimeMs = responseTimeMs
                        )
                    } else card
                }
            )
        }
    }

    fun pauseAutoEngine() {
        if (_uiState.value.autoEngineRunning) {
            _uiState.update {
                val next = !it.autoEnginePaused
                it.copy(
                    autoEnginePaused = next,
                    statusMessage = if (next) "Auto Engine paused" else "Auto Engine resumed"
                )
            }
        } else if (_uiState.value.qaRunning) {
            togglePauseQaCycle()
        } else {
            showMessage("No active batch run to pause")
        }
    }

    fun stopAllAutomation() {
        qaJob?.cancel()
        qaJob = null
        autoEngineJob?.cancel()
        autoEngineJob = null
        _uiState.update {
            it.copy(
                qaRunning = false,
                qaPaused = false,
                autoEngineRunning = false,
                autoEnginePaused = false,
                statusMessage = "All active runs stopped"
            )
        }
    }

    fun clearAllReports() {
        viewModelScope.launch {
            repository.clearReports()
            showMessage("QA reports cleared")
        }
    }

    // --- VPN & Public Proxy ---

    fun addVpnServer(
        name: String,
        host: String,
        port: Int,
        protocol: String,
        country: CountryPreset,
        notes: String
    ) {
        viewModelScope.launch {
            val cleanHost = host.trim()
            val cleanProto = protocol.uppercase().ifBlank { "HTTP" }
            val probe = qaEngine.testProxyConnection(cleanHost, port, cleanProto)
            val latency = if (probe.isLive) probe.latencyMs else qaEngine.testTcpServerLatency(cleanHost, port)
            val server = VpnServerEntity(
                name = name.ifBlank { "${country.name} Server" },
                host = cleanHost,
                port = port,
                protocol = cleanProto,
                countryCode = country.code,
                flagEmoji = country.flag,
                latencyMs = latency,
                isConnected = false,
                notes = if (probe.isLive) "Exit IP: ${probe.resolvedIp}" else notes.trim()
            )
            repository.addVpnServer(server)
            showMessage(
                if (probe.isLive) "${server.name} verified (${probe.resolvedIp}, ${probe.latencyMs}ms)"
                else "${server.name} added (${probe.detail})"
            )
        }
    }

    fun toggleConnectVpnServer(server: VpnServerEntity) {
        viewModelScope.launch {
            if (server.isConnected) {
                repository.updateVpnServer(server.copy(isConnected = false))
                val activeProfile = profiles.value.firstOrNull { it.id == _uiState.value.activeTabProfileId }
                bindWebViewProxyForProfile(activeProfile)
                showMessage("Disconnected ${server.name}")
            } else {
                val probe = qaEngine.testProxyConnection(server.host, server.port, server.protocol)
                repository.setConnectedVpnServer(null)
                val updated = server.copy(
                    isConnected = true,
                    latencyMs = if (probe.latencyMs > 0) probe.latencyMs else server.latencyMs,
                    notes = if (probe.isLive) "Exit IP: ${probe.resolvedIp}" else probe.detail
                )
                repository.updateVpnServer(updated)
                val activeProfile = profiles.value.firstOrNull { it.id == _uiState.value.activeTabProfileId }
                if (activeProfile == null || activeProfile.proxyHost.isBlank()) {
                    WebViewProxyManager.applyProxy(
                        UpstreamProxyConfig(updated.host, updated.port, updated.protocol)
                    )
                }
                showMessage(
                    if (probe.isLive) "Gateway active: ${server.name} (Exit IP ${probe.resolvedIp})"
                    else "Gateway selected (${probe.detail})"
                )
            }
        }
    }

    fun applyVpnServerToAllProfiles(server: VpnServerEntity) {
        viewModelScope.launch {
            val all = repository.getProfilesOnce()
            if (all.isEmpty()) {
                showMessage("No profiles to assign yet")
                return@launch
            }
            all.forEach { p ->
                val updated = p.copy(
                    proxyRaw = "${server.host}:${server.port}",
                    proxyProtocol = server.protocol,
                    proxyHost = server.host,
                    proxyPort = server.port,
                    proxyUser = "",
                    proxyPass = "",
                    proxyStatus = ProxyStatus.TESTING,
                    proxyError = ""
                )
                repository.updateProfile(updated)
                launch { testProfileProxy(updated) }
            }
            showMessage("Applied ${server.host}:${server.port} to ${all.size} profiles")
        }
    }

    fun deleteVpnServer(server: VpnServerEntity) {
        viewModelScope.launch {
            repository.deleteVpnServer(server.id)
            showMessage("Removed ${server.name}")
        }
    }

    fun fetchPublicProxyList() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingPublicProxies = true, publicProxyError = null) }
            val result = qaEngine.fetchPublicProxies()
            result.onSuccess { list ->
                _uiState.update {
                    it.copy(
                        isLoadingPublicProxies = false,
                        publicProxies = list,
                        publicProxyError = if (list.isEmpty()) "No public proxies returned right now" else null,
                        statusMessage = "Loaded ${list.size} public proxies"
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isLoadingPublicProxies = false,
                        publicProxyError = err.message?.take(80) ?: "Could not fetch public proxy list"
                    )
                }
            }
        }
    }

    fun testPublicProxyItem(item: PublicProxyItem) {
        viewModelScope.launch {
            val probe = qaEngine.testProxyConnection(item.host, item.port, item.protocol, timeoutSec = 7)
            _uiState.update { state ->
                state.copy(
                    publicProxies = state.publicProxies.map { p ->
                        if (p.host == item.host && p.port == item.port) {
                            p.copy(
                                latencyMs = probe.latencyMs,
                                status = if (probe.isLive) "LIVE" else "DEAD"
                            )
                        } else p
                    }
                )
            }
        }
    }

    fun assignPublicProxyToProfile(item: PublicProxyItem) {
        viewModelScope.launch {
            val current = repository.getProfilesOnce()
            if (current.isEmpty()) {
                val created = ProfileCatalog.createRandomProfile(
                    index = 1,
                    proxyInput = "${item.protocol.lowercase()}://${item.host}:${item.port}",
                    proxyProtocol = item.protocol
                )
                val id = repository.addProfile(created)
                testProfileProxy(created.copy(id = id))
                showMessage("Created Profile 1 with ${item.host}:${item.port}")
            } else {
                val target = current.firstOrNull { it.proxyHost.isBlank() } ?: current.first()
                val updated = target.copy(
                    proxyRaw = "${item.host}:${item.port}",
                    proxyProtocol = item.protocol,
                    proxyHost = item.host,
                    proxyPort = item.port,
                    proxyUser = "",
                    proxyPass = "",
                    proxyStatus = ProxyStatus.TESTING,
                    proxyError = ""
                )
                repository.updateProfile(updated)
                testProfileProxy(updated)
                showMessage("Assigned ${item.host}:${item.port} to ${target.name}")
            }
        }
    }

    // --- Privacy & Fingerprint ---

    fun selectPrivacyProfile(profileId: Long) {
        _uiState.update { it.copy(selectedPrivacyProfileId = profileId, fingerprintResult = null) }
    }

    fun setWebRtcProtection(enabled: Boolean) = _uiState.update { it.copy(webRtcProtection = enabled) }
    fun setTrackerProtection(enabled: Boolean) = _uiState.update { it.copy(trackerProtection = enabled) }
    fun setCanvasNoiseMode(enabled: Boolean) = _uiState.update { it.copy(canvasNoiseMode = enabled) }
    fun setAdsCountMode(enabled: Boolean) = _uiState.update { it.copy(adsCountMode = enabled) }

    fun randomizeProfileFingerprint(profile: BrowserProfileEntity) {
        viewModelScope.launch {
            val device = ProfileCatalog.devices.random()
            val country = ProfileCatalog.countries.random()
            val updated = profile.copy(
                deviceModel = device.model,
                androidVersion = device.androidVersion,
                ramGb = device.ramGb,
                screenResolution = device.screen,
                macDisplayId = ProfileCatalog.generateMacDisplayId(),
                userAgent = device.buildUserAgent(),
                language = country.language,
                timezone = country.timezone,
                countryCode = country.code,
                countryName = country.name,
                flagEmoji = country.flag,
                canvasSeed = ProfileCatalog.generateCanvasSeed()
            )
            repository.updateProfile(updated)
            showMessage("Fingerprint randomized for ${profile.name}")
        }
    }

    fun clearProfileCookies(profile: BrowserProfileEntity) {
        viewModelScope.launch {
            cookieVault.clearProfileVault(
                profileId = profile.id,
                clearLiveManager = _uiState.value.activeTabProfileId == profile.id
            )
            repository.updateProfile(profile.copy(cookiesCount = 0))
            showMessage("Cookie vault cleared for ${profile.name}")
        }
    }

    fun runLiveFingerprintTest(profile: BrowserProfileEntity) {
        viewModelScope.launch {
            _uiState.update { it.copy(isTestingFingerprint = true) }
            val effectiveProxy = resolveEffectiveProxy(profile)
            val result = qaEngine.runFingerprintTest(profile, effectiveProxy)
            if (result.success && profile.id > 0L) {
                repository.updateProfile(
                    profile.copy(
                        lastIp = result.publicIp,
                        lastLatencyMs = result.latencyMs,
                        proxyStatus = if (profile.proxyHost.isNotBlank()) ProxyStatus.LIVE else ProxyStatus.DIRECT,
                        proxyError = ""
                    )
                )
            }
            _uiState.update {
                it.copy(
                    isTestingFingerprint = false,
                    fingerprintResult = result,
                    statusMessage = result.note
                )
            }
        }
    }
}
