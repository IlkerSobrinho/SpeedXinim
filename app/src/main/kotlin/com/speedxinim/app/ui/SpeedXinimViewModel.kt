package com.speedxinim.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.speedxinim.app.data.local.SpeedTestHistoryEntity
import com.speedxinim.app.data.local.SpeedXinimDatabase
import com.speedxinim.app.data.local.UserPreferences
import com.speedxinim.app.data.repository.DeviceMetrics
import com.speedxinim.app.data.repository.DeviceRepository
import com.speedxinim.app.data.repository.HealthReport
import com.speedxinim.app.data.repository.NetworkRepository
import com.speedxinim.app.data.repository.RecentActiveApp
import com.speedxinim.app.data.repository.SecurityRepository
import com.speedxinim.app.data.repository.SpeedPhase
import com.speedxinim.app.data.repository.SpeedTestState
import com.speedxinim.app.data.repository.UpdateCheckResult
import com.speedxinim.app.data.repository.UpdateRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SpeedXinimUiState(
    val metrics: DeviceMetrics = DeviceMetrics(),
    val hasUsagePermission: Boolean = false,
    val recentApps: List<RecentActiveApp> = emptyList(),
    val isRefreshingMetrics: Boolean = false,

    val isScanningHealth: Boolean = false,
    val healthReport: HealthReport? = null,
    val trustedPackages: Set<String> = emptySet(),

    val speedTest: SpeedTestState = SpeedTestState(),
    val speedHistory: List<SpeedTestHistoryEntity> = emptyList(),

    val updateState: UpdateCheckResult = UpdateCheckResult.Idle
)

class SpeedXinimViewModel(application: Application) : AndroidViewModel(application) {

    private val database = SpeedXinimDatabase.getInstance(application)
    private val preferences = UserPreferences(application)
    private val deviceRepository = DeviceRepository(application)
    private val securityRepository = SecurityRepository(application)
    private val networkRepository = NetworkRepository(application, database.speedTestDao())
    private val updateRepository = UpdateRepository()

    private val _uiState = MutableStateFlow(SpeedXinimUiState())
    val uiState: StateFlow<SpeedXinimUiState> = _uiState.asStateFlow()

    init {
        refreshDashboard()
        observeSpeedHistory()
        observeTrustedApps()
    }

    private fun observeSpeedHistory() {
        viewModelScope.launch {
            networkRepository.observeHistory().collect { history ->
                _uiState.update { it.copy(speedHistory = history) }
            }
        }
    }

    private fun observeTrustedApps() {
        viewModelScope.launch {
            preferences.trustedPackages.collect { trusted ->
                val hadReport = _uiState.value.healthReport != null
                _uiState.update { it.copy(trustedPackages = trusted) }
                if (hadReport && !_uiState.value.isScanningHealth) {
                    val refreshed = securityRepository.runFullCheckup(trusted)
                    _uiState.update { it.copy(healthReport = refreshed) }
                }
            }
        }
    }

    fun refreshDashboard() {
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshingMetrics = true) }
            val metrics = deviceRepository.readMetrics()
            val hasUsage = deviceRepository.hasUsageStatsPermission()
            val recent = if (hasUsage) deviceRepository.getRecentActiveApps() else emptyList()
            val (connType, ssid) = networkRepository.detectConnectionInfo()
            _uiState.update { current ->
                current.copy(
                    metrics = metrics,
                    hasUsagePermission = hasUsage,
                    recentApps = recent,
                    isRefreshingMetrics = false,
                    speedTest = current.speedTest.copy(connectionType = connType, ssid = ssid)
                )
            }
        }
    }

    fun openUsageAccessSettings() {
        deviceRepository.openUsageAccessSettings()
    }

    fun openAppSettings(packageName: String) {
        deviceRepository.openAppSettings(packageName)
    }

    fun runHealthCheckup() {
        if (_uiState.value.isScanningHealth) return
        viewModelScope.launch {
            _uiState.update { it.copy(isScanningHealth = true) }
            val trusted = preferences.trustedPackages.first()
            val report = securityRepository.runFullCheckup(trusted)
            _uiState.update { it.copy(isScanningHealth = false, healthReport = report) }
        }
    }

    fun trustApp(packageName: String) {
        viewModelScope.launch {
            preferences.trustPackage(packageName)
        }
    }

    fun untrustApp(packageName: String) {
        viewModelScope.launch {
            preferences.untrustPackage(packageName)
        }
    }

    fun startSpeedTest() {
        val phase = _uiState.value.speedTest.phase
        if (phase == SpeedPhase.WARMUP ||
            phase == SpeedPhase.PING ||
            phase == SpeedPhase.DOWNLOAD ||
            phase == SpeedPhase.UPLOAD
        ) {
            return
        }
        viewModelScope.launch {
            networkRepository.runCalibratedSpeedTest { updated ->
                _uiState.update { it.copy(speedTest = updated) }
            }
        }
    }

    fun clearSpeedHistory() {
        viewModelScope.launch {
            networkRepository.clearHistory()
        }
    }

    fun checkUpdates() {
        if (_uiState.value.updateState is UpdateCheckResult.Checking) return
        viewModelScope.launch {
            _uiState.update { it.copy(updateState = UpdateCheckResult.Checking) }
            val result = updateRepository.checkForUpdates()
            _uiState.update { it.copy(updateState = result) }
        }
    }
}
