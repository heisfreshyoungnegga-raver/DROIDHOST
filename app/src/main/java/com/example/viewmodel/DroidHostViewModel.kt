package com.example.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.*
import com.example.data.repository.DroidHostRepository
import com.example.engine.CapabilityDetector
import com.example.engine.DeviceCapabilityProfile
import com.example.network.GeminiApiClient
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

sealed class Screen {
    object Onboarding : Screen()
    object Home : Screen()
    object VmList : Screen()
    object VmCreate : Screen()
    data class VmDisplay(val vmId: String) : Screen()
    object Marketplace : Screen()
    object CloudList : Screen()
    object Billing : Screen()
    object Settings : Screen()
}

@Suppress("UNCHECKED_CAST")
class DroidHostViewModelFactory(private val context: Context) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return DroidHostViewModel(context) as T
    }
}

class DroidHostViewModel(private val context: Context) : ViewModel() {
    private val repository = DroidHostRepository(context)

    // Current Navigation Screen State
    private val _currentScreen = MutableStateFlow<Screen>(Screen.Home)
    val currentScreen: StateFlow<Screen> = _currentScreen.asStateFlow()

    fun navigateTo(screen: Screen) {
        _currentScreen.value = screen
    }

    // Database UI States
    val userProfile: StateFlow<UserProfile?> = repository.userProfileFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val vms: StateFlow<List<VmProfile>> = repository.allVmsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val downloads: StateFlow<List<IsoDownload>> = repository.allDownloadsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val snapshots: StateFlow<List<VmSnapshot>> = repository.allSnapshotsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val auditLogs: StateFlow<List<AuditLog>> = repository.auditLogsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Hardware capability profile
    val deviceCapabilities: DeviceCapabilityProfile = CapabilityDetector.detect(context)

    // --- Actions ---
    fun updatePlan(planId: String) {
        viewModelScope.launch {
            repository.updatePlan(planId)
        }
    }

    fun createVm(
        name: String,
        description: String,
        osType: String,
        osVersion: String,
        osArchitecture: String,
        backend: String,
        ramMb: Int,
        cpuCores: Int,
        storageGb: Int,
        diskFormat: String,
        bootMode: String,
        networkMode: String,
        portForwards: String,
        audioEnabled: Boolean,
        usbOtgEnabled: Boolean,
        tpmEnabled: Boolean,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val id = repository.createVm(
                    name = name,
                    description = description,
                    osType = osType,
                    osVersion = osVersion,
                    osArchitecture = osArchitecture,
                    backend = backend,
                    ramMb = ramMb,
                    cpuCores = cpuCores,
                    storageGb = storageGb,
                    diskFormat = diskFormat,
                    bootMode = bootMode,
                    networkMode = networkMode,
                    portForwards = portForwards,
                    audioEnabled = audioEnabled,
                    usbOtgEnabled = usbOtgEnabled,
                    tpmEnabled = tpmEnabled
                )
                onSuccess(id)
            } catch (e: Exception) {
                onError(e.message ?: "Configuration error")
            }
        }
    }

    fun deleteVm(vmId: String, onError: (String) -> Unit) {
        viewModelScope.launch {
            try {
                repository.deleteVm(vmId)
            } catch (e: Exception) {
                onError(e.message ?: "Authentication error")
            }
        }
    }

    fun startVm(vmId: String) = repository.startVm(vmId)

    fun pauseVm(vmId: String) {
        viewModelScope.launch { repository.pauseVm(vmId) }
    }

    fun resumeVm(vmId: String) = repository.resumeVm(vmId)

    fun stopVm(vmId: String) {
        viewModelScope.launch { repository.stopVm(vmId) }
    }

    fun forceStopVm(vmId: String) {
        viewModelScope.launch { repository.forceStopVm(vmId) }
    }

    fun getVmConsoleLogs(vmId: String): List<String> = repository.getVmConsoleLogs(vmId)

    fun getVmLatestMetrics(vmId: String): DroidHostRepository.SimulatedMetrics = repository.getVmLatestMetrics(vmId)

    fun getVmMetricsHistory(vmId: String): List<DroidHostRepository.SimulatedMetrics> = repository.getVmMetricsHistory(vmId)

    // --- ISO Downloader ---
    fun startIsoDownload(
        catalogId: String,
        isoName: String,
        isoUrl: String,
        isoVersion: String,
        isoArchitecture: String,
        totalBytes: Long
    ) {
        repository.startIsoDownload(catalogId, isoName, isoUrl, isoVersion, isoArchitecture, totalBytes)
    }

    fun pauseDownload(id: String) {
        viewModelScope.launch { repository.pauseDownload(id) }
    }

    fun deleteDownload(id: String) {
        viewModelScope.launch { repository.deleteDownload(id) }
    }

    // --- Snapshots ---
    fun createSnapshot(vmId: String, name: String, description: String, type: String = "full") {
        viewModelScope.launch {
            repository.createSnapshot(vmId, name, description, type)
        }
    }

    fun deleteSnapshot(snapshotId: String) {
        viewModelScope.launch {
            repository.deleteSnapshot(snapshotId)
        }
    }

    fun revertToSnapshot(snapshotId: String, vmId: String) {
        viewModelScope.launch {
            repository.revertToSnapshot(snapshotId, vmId)
        }
    }

    fun updateVmHardware(
        vmId: String,
        ramMb: Int,
        cpuCores: Int,
        storageGb: Int,
        backend: String,
        bootMode: String,
        networkMode: String,
        audioEnabled: Boolean,
        usbOtgEnabled: Boolean,
        tpmEnabled: Boolean
    ) {
        viewModelScope.launch {
            repository.updateVmHardware(
                vmId = vmId,
                ramMb = ramMb,
                cpuCores = cpuCores,
                storageGb = storageGb,
                backend = backend,
                bootMode = bootMode,
                networkMode = networkMode,
                audioEnabled = audioEnabled,
                usbOtgEnabled = usbOtgEnabled,
                tpmEnabled = tpmEnabled
            )
        }
    }

    // --- Gemini AI Chat integration ---
    data class ChatMessage(val role: String, val message: String, val timestamp: Long = System.currentTimeMillis())
    
    private val _chatHistory = MutableStateFlow<List<ChatMessage>>(emptyList())
    val chatHistory: StateFlow<List<ChatMessage>> = _chatHistory.asStateFlow()

    private val _isChatLoading = MutableStateFlow(false)
    val isChatLoading: StateFlow<Boolean> = _isChatLoading.asStateFlow()

    fun sendChatMessage(prompt: String, vmId: String?) {
        if (prompt.isBlank()) return
        val currentList = _chatHistory.value.toMutableList()
        currentList.add(ChatMessage("user", prompt))
        _chatHistory.value = currentList

        viewModelScope.launch {
            _isChatLoading.value = true
            // Load contextual parameters
            var instruction = "You are the DroidHost AI Assistant, an expert in mobile virtualization."
            if (vmId != null) {
                val vm = repository.getVmFlow(vmId).firstOrNull()
                if (vm != null) {
                    val metrics = repository.getVmLatestMetrics(vmId)
                    instruction = """
                        You are the DroidHost AI Assistant, an expert in mobile virtualization, QEMU, Android hosts, and hardware platforms.
                        
                        GUEST VM DETAILS:
                        VM Name: ${vm.name}
                        OS Family: ${vm.osType} (${vm.osVersion})
                        Cores assigned: ${vm.cpuCores} | Memory: ${vm.ramMb} MB
                        Status: ${vm.status}
                        Backend Mode: ${vm.backend}
                        
                        LIVE GAUGES:
                        Current CPU Load: ${metrics.cpuPercent}%
                        Memory Used: ${metrics.ramUsedMb} MB
                        Disk write activity: ${metrics.diskWriteKbps} kBps
                        
                        HOST HARDWARE:
                        Chip model: ${deviceCapabilities.deviceModel}
                        KVM Direct Virtualisation Access: ${if (deviceCapabilities.kvmAvailable) "ENABLED" else "DISABLED (Simulated fallback active)"}
                        Score: ${deviceCapabilities.capabilityScore}/100 Tier: ${deviceCapabilities.performanceTier.uppercase()}
                        
                        RULES:
                        - Give technically deep, completely correct, concise answers.
                        - Do not invent placeholders.
                        - Recommend specific virtualised interfaces, e.g. virtio-net, virtio-gpu for 3D acceleration.
                    """.trimIndent()
                }
            }

            // Create serialised history for GeminiApiClient
            val apiHistory = _chatHistory.value.map { Pair(it.role, it.message) }

            val response = GeminiApiClient.chat(prompt, systemInstruction = instruction, history = apiHistory)
            
            val updatedList = _chatHistory.value.toMutableList()
            updatedList.add(ChatMessage("model", response))
            _chatHistory.value = updatedList
            _isChatLoading.value = false
        }
    }

    fun clearChat() {
        _chatHistory.value = emptyList()
    }
}
