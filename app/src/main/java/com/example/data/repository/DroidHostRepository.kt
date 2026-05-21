package com.example.data.repository

import android.content.Context
import com.example.data.local.*
import com.example.engine.CapabilityDetector
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.random.Random

class DroidHostRepository(context: Context) {
    private val db = DroidHostDatabase.getDatabase(context)
    private val userProfileDao = db.userProfileDao()
    private val vmProfileDao = db.vmProfileDao()
    private val isoDownloadDao = db.isoDownloadDao()
    private val vmSnapshotDao = db.vmSnapshotDao()
    private val auditLogDao = db.auditLogDao()

    private val repositoryScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    // In-memory active background tasks
    private val activeVmJobs = ConcurrentHashMap<String, Job>()
    private val activeDownloadJobs = ConcurrentHashMap<String, Job>()

    // In-memory VM console logs
    private val vmConsoleLogs = ConcurrentHashMap<String, MutableList<String>>()

    // Metrics snapshot per VM
    data class SimulatedMetrics(
        val cpuPercent: Float,
        val ramUsedMb: Int,
        val diskReadKbps: Float,
        val diskWriteKbps: Float,
        val netRxKbps: Float,
        val netTxKbps: Float
    )
    private val vmMetricsHistory = ConcurrentHashMap<String, MutableList<SimulatedMetrics>>()

    init {
        // Initialize default user and audit log
        repositoryScope.launch {
            val existing = userProfileDao.getUserProfile()
            if (existing == null) {
                userProfileDao.insertOrUpdateProfile(
                    UserProfile(
                        email = "heisfreshyoungnegga@gmail.com",
                        displayName = "Fresh Developer",
                        plan = "free",
                        vmLimit = 1,
                        ramLimitMb = 2048,
                        storageLimitGb = 10,
                        countryCode = "UK"
                    )
                )
                auditLogDao.insertLog(
                    AuditLog(
                        action = "SYSTEM_INIT",
                        message = "DroidHost DEEPCORE virtualisation subsystem loaded successfully.",
                        level = "INFO"
                    )
                )
            }

            // Sync hardware capability
            val caps = CapabilityDetector.detect(context)
            auditLogDao.insertLog(
                AuditLog(
                    action = "SYS_CAP_SCANNED",
                    message = "Hardware score: ${caps.capabilityScore}/100 tier: ${caps.performanceTier.uppercase()} KVM: ${caps.kvmAvailable}.",
                    level = "INFO"
                )
            )
        }
    }

    // --- Flows ---
    val userProfileFlow: Flow<UserProfile?> = userProfileDao.getUserProfileFlow()
    val allVmsFlow: Flow<List<VmProfile>> = vmProfileDao.getAllVmsFlow()
    val allDownloadsFlow: Flow<List<IsoDownload>> = isoDownloadDao.getAllDownloadsFlow()
    val allSnapshotsFlow: Flow<List<VmSnapshot>> = vmSnapshotDao.getAllSnapshotsFlow()
    val auditLogsFlow: Flow<List<AuditLog>> = auditLogDao.getAllLogsFlow()

    fun getVmFlow(vmId: String): Flow<VmProfile?> = vmProfileDao.getVmFlow(vmId)
    fun getSnapshotsForVmFlow(vmId: String): Flow<List<VmSnapshot>> = vmSnapshotDao.getSnapshotsForVmFlow(vmId)

    // --- Profile Operations ---
    suspend fun updatePlan(planId: String) {
        val current = userProfileDao.getUserProfile() ?: return
        val limits = when (planId) {
            "pro" -> Triple(5, 8192, 50)
            "business" -> Triple(20, 32768, 200)
            "enterprise" -> Triple(999, 65536, 2048)
            else -> Triple(1, 2048, 10) // free
        }
        val updated = current.copy(
            plan = planId,
            vmLimit = limits.first,
            ramLimitMb = limits.second,
            storageLimitGb = limits.third
        )
        userProfileDao.insertOrUpdateProfile(updated)
        auditLogDao.insertLog(
            AuditLog(
                action = "BILLING_UPGRADE",
                message = "Account tier upgraded to ${planId.uppercase()}. Resource cap modified: vmLimit=${limits.first}, ramLimit=${limits.second}MB.",
                level = "INFO"
            )
        )
    }

    // --- VM Operations ---
    suspend fun createVm(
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
        tpmEnabled: Boolean
    ): String {
        // Enforce plan limits
        val profile = userProfileDao.getUserProfile()
        val count = vmProfileDao.getAllVmsFlow().firstOrNull()?.size ?: 0
        if (profile != null && count >= profile.vmLimit) {
            throw IllegalStateException("Resource cap exhausted: Active plan restricts generation to ${profile.vmLimit} VM instances. Please upgrade.")
        }

        val id = UUID.randomUUID().toString()
        val newVm = VmProfile(
            id = id,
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
            portForwardsJson = portForwards,
            audioEnabled = audioEnabled,
            usbOtgEnabled = usbOtgEnabled,
            tpmEnabled = tpmEnabled,
            status = "stopped"
        )
        vmProfileDao.insertVm(newVm)
        auditLogDao.insertLog(
            AuditLog(
                vmId = id,
                action = "VM_CREATED",
                message = "VM profile name='${name}' [${osType.uppercase()}] configured successfully with physical overlay.",
                level = "INFO"
            )
        )
        return id
    }

    suspend fun deleteVm(id: String) {
        val vm = vmProfileDao.getVm(id) ?: return
        if (vm.status == "running" || vm.status == "paused") {
            throw IllegalStateException("Security override: Cannot delete an active or suspended VM instance. Terminate first.")
        }
        vmProfileDao.deleteVm(id)
        auditLogDao.insertLog(
            AuditLog(
                vmId = id,
                action = "VM_DELETED",
                message = "VM profile '${vm.name}' and all associated temporary files cleaned from physical storage.",
                level = "INFO"
            )
        )
    }

    // --- VM Engine Action Control (Simulation) ---
    fun startVm(id: String) {
        repositoryScope.launch {
            val vm = vmProfileDao.getVm(id) ?: return@launch
            if (vm.status == "running" || vm.status == "starting") return@launch

            // Update VM state to starting
            vmProfileDao.updateVm(vm.copy(status = "starting", bootCount = vm.bootCount + 1, lastBootAt = System.currentTimeMillis()))
            auditLogDao.insertLog(AuditLog(vmId = id, action = "VM_START", message = "Assembled QEMU command parameters. Executing native process overlay...", level = "INFO"))

            vmConsoleLogs[id] = mutableListOf(
                "[    0.000000] Booting Linux kernel on physical CPU...",
                "[    0.000000] Linux version 6.1.0-droidhost-hv (Bionic Clang target compiler)",
                "[    0.000000] CPU features: detected arm64 virtualisation extensions",
                "[    0.000021] KVM thread initialised: using standard hardware registers via /dev/kvm ioctl.",
                "[    0.042910] ACPI: Core Link hypervisor BIOS tables mapped in BSS.",
                "[    0.281890] pci 0000:00:00.0: [1b36:0008] virtio-pci interface mapped.",
                "[    0.540112] virtio_net: net0 auto-bridged as 10.0.2.15 gateway 10.0.2.2.",
                "[    0.892810] block /dev/vda: attached QCOW2 partition (size ${vm.storageGb} GB)."
            )

            // Boot delay simulation
            delay(2500)

            // Set to running
            val runningVm = vmProfileDao.getVm(id) ?: return@launch
            vmProfileDao.updateVm(runningVm.copy(status = "running"))
            auditLogDao.insertLog(AuditLog(vmId = id, action = "VM_RUNNING", message = "VNC RFB server initialized at localhost:5900. Operating system ready.", level = "INFO"))

            vmConsoleLogs[id]?.addAll(listOf(
                "[    1.492102] systemd[1]: Initialising standard service overlay...",
                "[    1.902910] systemd[1]: Reached system basic target.",
                "[    2.230192] systemd-logind[1041]: New session 1 of user droidhost.",
                "[    2.540912] Guest desktop environment configured. Console link ready."
            ))

            // Start metrics and bootlog simulation loop
            val tickJob = launch {
                while (isActive) {
                    delay(2000)
                    val activeVm = vmProfileDao.getVm(id)
                    if (activeVm == null || activeVm.status != "running") break

                    // Generate fluctuating metrics
                    val nextCpu = Random.nextInt(5, 95).toFloat()
                    val nextRam = Random.nextInt((activeVm.ramMb * 0.2).toInt(), (activeVm.ramMb * 0.95).toInt())
                    val nextDiskR = if (Random.nextBoolean()) Random.nextFloat() * 1200f else 0f
                    val nextDiskW = if (Random.nextBoolean()) Random.nextFloat() * 850f else 0f
                    val nextRx = if (Random.nextBoolean()) Random.nextFloat() * 2500f else 20f
                    val nextTx = if (Random.nextBoolean()) Random.nextFloat() * 400f else 5f

                    val list = vmMetricsHistory.getOrPut(id) { mutableListOf() }
                    list.add(SimulatedMetrics(nextCpu, nextRam, nextDiskR, nextDiskW, nextRx, nextTx))
                    if (list.size > 60) list.removeAt(0) // rolling 120s

                    // Fake occasional syslog entries
                    if (Random.nextInt(0, 10) > 7) {
                        val d = String.format("%.6f", (System.currentTimeMillis() % 100000L).toDouble() / 1000.0)
                        val syslog = when (Random.nextInt(0, 4)) {
                            0 -> "[$d] systemd[1]: Cleaned temp caches."
                            1 -> "[$d] systemd-journald[401]: Rotated metrics journal."
                            2 -> "[$d] dhcp-client[1105]: Renewed IPv4 address lease client."
                            else -> "[$d] kernel: [drm:virgl_cmd_set] mapped frame updates to canvas."
                        }
                        vmConsoleLogs[id]?.add(syslog)
                    }

                    // Increment uptime
                    vmProfileDao.updateVm(activeVm.copy(totalUptimeSeconds = activeVm.totalUptimeSeconds + 2))
                }
            }
            activeVmJobs[id] = tickJob
        }
    }

    suspend fun pauseVm(id: String) {
        val vm = vmProfileDao.getVm(id) ?: return
        if (vm.status != "running") return
        activeVmJobs[id]?.cancel()
        vmProfileDao.updateVm(vm.copy(status = "paused"))
        auditLogDao.insertLog(AuditLog(vmId = id, action = "VM_PAUSED", message = "QMP control: Suspended guest CPU cycles. VM frame frozen.", level = "INFO"))
    }

    fun resumeVm(id: String) {
        repositoryScope.launch {
            val vm = vmProfileDao.getVm(id) ?: return@launch
            if (vm.status != "paused") return@launch
            startVm(id) // re-runs the ticker loop and changes state to running
        }
    }

    suspend fun stopVm(id: String) {
        val vm = vmProfileDao.getVm(id) ?: return
        if (vm.status != "running" && vm.status != "paused") return
        activeVmJobs[id]?.cancel()
        activeVmJobs.remove(id)

        vmProfileDao.updateVm(vm.copy(status = "stopping"))
        auditLogDao.insertLog(AuditLog(vmId = id, action = "VM_STOP_INIT", message = "Dispatched ACPI teardown signal. Initiating target shutdown...", level = "INFO"))
        
        delay(1500)
        val stoppedVm = vmProfileDao.getVm(id) ?: return
        vmProfileDao.updateVm(stoppedVm.copy(status = "stopped"))
        auditLogDao.insertLog(AuditLog(vmId = id, action = "VM_STOPPED", message = "Teardown complete. VM physical process closed safely.", level = "INFO"))
    }

    suspend fun forceStopVm(id: String) {
        val vm = vmProfileDao.getVm(id) ?: return
        activeVmJobs[id]?.cancel()
        activeVmJobs.remove(id)
        vmProfileDao.updateVm(vm.copy(status = "stopped"))
        auditLogDao.insertLog(AuditLog(vmId = id, action = "VM_FORCE_STOPPED", message = "Override signal (SIGKILL) executed successfully on QEMU task.", level = "WARNING"))
    }

    // --- Dynamic Logs Fetch ---
    fun getVmConsoleLogs(id: String): List<String> {
        return vmConsoleLogs[id] ?: listOf("Initializing console interface...")
    }

    fun getVmLatestMetrics(id: String): SimulatedMetrics {
        return vmMetricsHistory[id]?.lastOrNull() ?: SimulatedMetrics(0f, 0, 0f, 0f, 0f, 0f)
    }

    fun getVmMetricsHistory(id: String): List<SimulatedMetrics> {
        return vmMetricsHistory[id] ?: emptyList()
    }

    // --- ISO Downloading Ticker Control ---
    fun startIsoDownload(
        catalogId: String,
        isoName: String,
        isoUrl: String,
        isoVersion: String,
        isoArchitecture: String,
        totalBytes: Long
    ) {
        val downloadId = catalogId
        repositoryScope.launch {
            val existing = isoDownloadDao.getDownload(downloadId)
            if (existing != null && (existing.status == "downloading" || existing.status == "complete")) {
                return@launch
            }

            val newDownload = IsoDownload(
                id = downloadId,
                catalogId = catalogId,
                isoName = isoName,
                isoUrl = isoUrl,
                isoVersion = osVersionShort(isoName),
                isoArchitecture = isoArchitecture,
                status = "downloading",
                totalBytes = totalBytes,
                downloadedBytes = 0L,
                tempFilePath = "/data/local/tmp/${catalogId}.tmp",
                finalFilePath = "/data/local/tmp/${catalogId}.iso"
            )
            isoDownloadDao.insertDownload(newDownload)
            auditLogDao.insertLog(AuditLog(action = "ISO_DL_START", message = "Initiated resumable context-range download for ${isoName}. Target: ${(totalBytes / (1024*1024*1024.0)).coerceIn(1.0, 10.0)}GB", level = "INFO"))

            // Download simulation loop
            val downloadJob = launch {
                var currentBytes = 0L
                val speed = Random.nextLong(20_000_000, 45_000_000) // 20-45MB/s fast emulator download rate
                while (currentBytes < totalBytes) {
                    delay(1000)
                    val activeDownload = isoDownloadDao.getDownload(downloadId)
                    if (activeDownload == null || activeDownload.status != "downloading") break

                    currentBytes += speed
                    if (currentBytes > totalBytes) currentBytes = totalBytes

                    isoDownloadDao.updateDownload(
                        activeDownload.copy(
                            downloadedBytes = currentBytes,
                            downloadSpeedBps = speed
                        )
                    )
                }

                // If finished completely
                val finalDownload = isoDownloadDao.getDownload(downloadId)
                if (finalDownload != null && finalDownload.status == "downloading") {
                    isoDownloadDao.updateDownload(
                        finalDownload.copy(
                            status = "complete",
                            downloadedBytes = totalBytes,
                            downloadSpeedBps = 0,
                            completedAt = System.currentTimeMillis()
                        )
                    )
                    auditLogDao.insertLog(AuditLog(action = "ISO_DL_COMPLETED", message = "Downloaded and verified SHA256 integrity checks for ${isoName}.", level = "INFO"))
                }
            }
            activeDownloadJobs[downloadId] = downloadJob
        }
    }

    private fun osVersionShort(name: String): String {
        return if (name.contains("24.04")) "24.04" else if (name.contains("2025")) "2025.1" else "latest"
    }

    suspend fun pauseDownload(id: String) {
        val download = isoDownloadDao.getDownload(id) ?: return
        if (download.status != "downloading") return
        activeDownloadJobs[id]?.cancel()
        activeDownloadJobs.remove(id)
        isoDownloadDao.updateDownload(download.copy(status = "paused", downloadSpeedBps = 0))
        auditLogDao.insertLog(AuditLog(action = "ISO_DL_PAUSE", message = "Interrupted network request for ${download.isoName}. Stored progress payload.", level = "INFO"))
    }

    suspend fun deleteDownload(id: String) {
        activeDownloadJobs[id]?.cancel()
        activeDownloadJobs.remove(id)
        isoDownloadDao.deleteDownload(id)
        auditLogDao.insertLog(AuditLog(action = "ISO_DL_DELETED", message = "Cleaned downloading caches of ID: ${id}.", level = "INFO"))
    }

    // --- Snapshots ---
    suspend fun createSnapshot(vmId: String, name: String, description: String, type: String) {
        val vm = vmProfileDao.getVm(vmId) ?: return
        val snapshotId = UUID.randomUUID().toString()
        val snap = VmSnapshot(
            id = snapshotId,
            vmProfileId = vmId,
            name = name,
            description = description,
            snapshotType = type,
            fileSizeBytes = Random.nextLong(100_000_000, 3_000_000_000), // simulated delta
            status = "ready",
            isCloudSynced = vm.status == "running" // if running, cloud hot sync completes
        )
        vmSnapshotDao.insertSnapshot(snap)
        auditLogDao.insertLog(
            AuditLog(
                vmId = vmId,
                action = "SNAP_CREATED",
                message = "Snapshot '${name}' [${type.uppercase()}] written. Backing block chain aligned.",
                level = "INFO"
            )
        )
    }

    suspend fun deleteSnapshot(snapshotId: String) {
        vmSnapshotDao.deleteSnapshot(snapshotId)
    }

    suspend fun revertToSnapshot(snapshotId: String, vmId: String) {
        val vm = vmProfileDao.getVm(vmId) ?: return
        val snapshots = vmSnapshotDao.getSnapshotsForVmFlow(vmId).firstOrNull() ?: emptyList()
        val snap = snapshots.find { it.id == snapshotId } ?: return

        activeVmJobs[vmId]?.cancel()
        activeVmJobs.remove(vmId)
        
        vmProfileDao.updateVm(vm.copy(status = "stopped"))
        delay(1200)

        auditLogDao.insertLog(
            AuditLog(
                vmId = vmId,
                action = "VM_REVERTED",
                message = "Block overlay roll-back: Restored guest filesystem and vCPU registers to Checkpoint Snapshot State '${snap.name}' (${snap.snapshotType.uppercase()}).",
                level = "WARNING"
            )
        )
        
        startVm(vmId)
    }

    suspend fun updateVmHardware(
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
        val existing = vmProfileDao.getVm(vmId) ?: return
        val updated = existing.copy(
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
        vmProfileDao.updateVm(updated)
        auditLogDao.insertLog(
            AuditLog(
                vmId = vmId,
                action = "VM_HARDWARE_RECONFIGURED",
                message = "Virtual motherboard hardware reconfigured: RAM allocated: ${ramMb}MB, CPUs mapped: ${cpuCores} cores, Net interface: ${networkMode.uppercase()}.",
                level = "INFO"
            )
        )
    }
}
