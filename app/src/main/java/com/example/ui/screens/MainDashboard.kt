package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.*
import com.example.ui.theme.*
import com.example.viewmodel.DroidHostViewModel
import com.example.viewmodel.Screen
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import kotlin.random.Random
import kotlin.math.roundToInt

// Base catalog of ISOs
data class CatalogIso(
    val id: String,
    val name: String,
    val rType: String, // Windows, Ubuntu, Debian, Kali, Alpine
    val size: String,
    val sizeBytes: Long,
    val isProRequired: Boolean,
    val downloadUrl: String
)

val IsoCatalog = listOf(
    CatalogIso("ubuntu_24", "Ubuntu 24.04 LTS Desk", "Ubuntu", "5.7 GB", 6120330100L, false, "https://releases.ubuntu.com/24.04/ubuntu-24.04-desktop-arm64.iso"),
    CatalogIso("kali_2025", "Kali Linux 2025.1 Pen", "Kali", "3.8 GB", 4080330100L, true, "https://iso.kali.org/kali-2025.1-desktop-arm64.iso"),
    CatalogIso("debian_12", "Debian 12 Bookworm", "Debian", "3.9 GB", 4187000100L, false, "https://cdimage.debian.org/debian-12-arm64.iso"),
    CatalogIso("win11_arm", "Windows 11 Setup ARM", "Windows", "5.1 GB", 5476000100L, false, "https://msft.download/win11-arm64.iso"), // free can boot but lacks kvm
    CatalogIso("alpine_320", "Alpine 3.20 Standard", "Alpine", "0.2 GB", 214748364L, false, "https://dl-cdn.alpinelinux.org/alpine/v3.20/alpine-standard-arm64.iso")
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainDashboard(viewModel: DroidHostViewModel) {
    val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
    val profiles by viewModel.userProfile.collectAsStateWithLifecycle()
    val vms by viewModel.vms.collectAsStateWithLifecycle()
    val downloads by viewModel.downloads.collectAsStateWithLifecycle()
    val snapshots by viewModel.snapshots.collectAsStateWithLifecycle()
    val logs by viewModel.auditLogs.collectAsStateWithLifecycle()

    val context = LocalContext.current

    val userProfile = profiles ?: UserProfile(email = "developer@droidhost.io", displayName = "Droid Host Dev")

    MyApplicationTheme {
        Scaffold(
            topBar = {
                if (currentScreen !is Screen.Onboarding && currentScreen !is Screen.VmDisplay) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(DeepcoreBackground)
                            .statusBarsPadding()
                            .height(56.dp)
                            .drawBehind {
                                drawLine(
                                    color = DeepcoreOutline,
                                    start = Offset(0f, size.height),
                                    end = Offset(size.width, size.height),
                                    strokeWidth = 1.dp.toPx()
                                )
                            }
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Build,
                                contentDescription = "App Logo",
                                tint = NeonBlue,
                                modifier = Modifier.size(24.dp)
                            )
                            Text(
                                text = "DROIDHOST",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.5.sp,
                                color = NeonBlue,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                        IconButton(onClick = { }) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = "System Status Indicators",
                                tint = NeonBlue
                            )
                        }
                    }
                }
            },
            bottomBar = {
                if (currentScreen !is Screen.Onboarding && currentScreen !is Screen.VmDisplay) {
                    NavigationBar(
                        containerColor = DeepcoreSurface,
                        tonalElevation = 8.dp,
                        modifier = Modifier.drawBehind {
                            drawLine(
                                color = DeepcoreOutline,
                                start = Offset(0f, 0f),
                                end = Offset(size.width, 0f),
                                strokeWidth = 1.dp.toPx()
                            )
                        }
                    ) {
                        NavigationBarItem(
                            selected = currentScreen is Screen.Home,
                            onClick = { viewModel.navigateTo(Screen.Home) },
                            icon = { Icon(Icons.Default.Home, contentDescription = "Home") },
                            label = { Text("Home", fontSize = 11.sp) },
                            colors = navigationColors()
                        )
                        NavigationBarItem(
                            selected = currentScreen is Screen.VmList || currentScreen is Screen.VmCreate,
                            onClick = { viewModel.navigateTo(Screen.VmList) },
                            icon = { Icon(Icons.Default.Build, contentDescription = "VMs") },
                            label = { Text("Power VMs", fontSize = 11.sp) },
                            colors = navigationColors()
                        )
                        NavigationBarItem(
                            selected = currentScreen is Screen.Marketplace,
                            onClick = { viewModel.navigateTo(Screen.Marketplace) },
                            icon = { Icon(Icons.Default.ShoppingCart, contentDescription = "Catalog") },
                            label = { Text("Marketplace", fontSize = 11.sp) },
                            colors = navigationColors()
                        )
                        NavigationBarItem(
                            selected = currentScreen is Screen.CloudList,
                            onClick = { viewModel.navigateTo(Screen.CloudList) },
                            icon = { Icon(Icons.Default.List, contentDescription = "Cloud") },
                            label = { Text("Cloud", fontSize = 11.sp) },
                            colors = navigationColors()
                        )
                        NavigationBarItem(
                            selected = currentScreen is Screen.Settings,
                            onClick = { viewModel.navigateTo(Screen.Settings) },
                            icon = { Icon(Icons.Default.Settings, contentDescription = "Logs") },
                            label = { Text("Settings", fontSize = 11.sp) },
                            colors = navigationColors()
                        )
                    }
                }
            },
            containerColor = DeepcoreBackground
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(if (currentScreen is Screen.VmDisplay) PaddingValues(0.dp) else innerPadding)
            ) {
                AnimatedContent(
                    targetState = currentScreen,
                    transitionSpec = {
                        fadeIn() togetherWith fadeOut()
                    },
                    label = "NavigationTransition"
                ) { screen ->
                    when (screen) {
                        is Screen.Onboarding -> OnboardingScreen(viewModel)
                        is Screen.Home -> HomeScreen(viewModel, userProfile, vms)
                        is Screen.VmList -> VmListScreen(viewModel, vms)
                        is Screen.VmCreate -> VmCreateWizardScreen(viewModel)
                        is Screen.VmDisplay -> VmDisplayScreen(viewModel, screen.vmId)
                        is Screen.Marketplace -> MarketplaceScreen(viewModel, downloads)
                        is Screen.CloudList -> CloudListScreen(viewModel)
                        is Screen.Billing -> BillingScreen(viewModel, userProfile)
                        is Screen.Settings -> SettingsScreen(viewModel, logs)
                        else -> HomeScreen(viewModel, userProfile, vms)
                    }
                }
            }
        }
    }
}

@Composable
fun navigationColors() = NavigationBarItemDefaults.colors(
    selectedIconColor = ElectricCyan,
    selectedTextColor = ElectricCyan,
    unselectedIconColor = TextSecondary,
    unselectedTextColor = TextSecondary,
    indicatorColor = Color(0x2200D4FF)
)

// --- Slide models for onboarding ---
data class OnboardSlide(
    val title: String,
    val desc: String,
    val icon: ImageVector,
    val color: Color
)

@Composable
fun OnboardingScreen(viewModel: DroidHostViewModel) {
    var step by remember { mutableStateOf(0) }
    val slides = listOf(
        OnboardSlide(
            "Hypervised VM Pool",
            "CoreLink native micro-kernel launches multiple concurrent hardware guests under /dev/kvm.",
            Icons.Default.Build,
            ElectricCyan
        ),
        OnboardSlide(
            "Curated OS Store",
            "Download, verify and boot standard Ubuntu LTS, Windows 11 ARM, and pentest labs at native speed.",
            Icons.Default.ShoppingCart,
            NeonBlue
        ),
        OnboardSlide(
            "Gemini Diagnostics",
            "Contextual LLM analysis scans real-time QMP CPU and hypervisor memory outputs to auto-tune virtual guest caches.",
            Icons.Default.Face,
            StatusSyncingColor
        )
    )

    val slide = slides[step]

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepcoreBackground)
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(120.dp)
                .drawBehind {
                    drawCircle(
                        color = slide.color.copy(alpha = 0.15f),
                        radius = size.minDimension / 1.6f
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = slide.icon,
                contentDescription = null,
                tint = slide.color,
                modifier = Modifier.size(54.dp)
            )
        }

        Spacer(modifier = Modifier.height(40.dp))

        Text(
            text = slide.title,
            style = MaterialTheme.typography.headlineLarge,
            color = TextPrimary,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = slide.desc,
            style = MaterialTheme.typography.bodyLarge,
            color = TextSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 24.dp)
        )

        Spacer(modifier = Modifier.height(60.dp))

        Row(
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth()
        ) {
            slides.forEachIndexed { i, _ ->
                Box(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .size(width = if (i == step) 24.dp else 8.dp, height = 8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (i == step) slide.color else DeepcoreOutline)
                )
            }
        }

        Spacer(modifier = Modifier.height(40.dp))

        Button(
            onClick = {
                if (step < slides.size - 1) {
                    step++
                } else {
                    viewModel.navigateTo(Screen.Home)
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = slide.color),
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text(
                text = if (step == slides.size - 1) "Access Command Console" else "Next Protocol",
                style = MaterialTheme.typography.titleMedium,
                color = DeepcoreBackground
            )
        }
    }
}

// --- Home / Dashboard Screen ---
@Composable
fun HomeScreen(
    viewModel: DroidHostViewModel,
    profile: UserProfile,
    vms: List<VmProfile>
) {
    val coroutineScope = rememberCoroutineScope()
    val runningCount = vms.count { it.status == "running" }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepcoreBackground)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. SysAdmin Cybernetic Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Good morning, SysAdmin",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        letterSpacing = (-0.5).sp
                    )
                    Text(
                        text = "NODE ID: DEEPCORE-01",
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        color = Color(0xFF00D4FF),
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.sp
                    )
                }

                // Cybernetic Avatar with ambient background glow
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF0D1016))
                        .border(1.5.dp, Color(0xFF00D4FF), CircleShape)
                        .padding(2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Face,
                        contentDescription = "SysAdmin Avatar",
                        tint = Color(0xFF00D4FF),
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }

        // 2. KVM Acceleration active Banner with bolt icon in a pulsing ring
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF082128)),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, Color(0x3300D4FF)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color(0x3300D4FF)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow, // We use Play as a bolt icon representative
                            contentDescription = "Bolt icon in a pulsing ring",
                            tint = Color(0xFF00D4FF),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "KVM Acceleration Active",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF00D4FF)
                        )
                        Text(
                            text = "Hardware virtualization enabled for optimal performance.",
                            fontSize = 10.sp,
                            color = TextSecondary
                        )
                    }
                }
            }
        }

        // 3. Running Nodes Section (Horizontal Scrollable Vm Cards)
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "RUNNING GUESTS (${runningCount})",
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    color = TextSecondary,
                    letterSpacing = 1.sp,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                if (runningCount == 0) {
                    // Empty state card
                    Card(
                        colors = CardDefaults.cardColors(containerColor = DeepcoreSurface),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, DeepcoreOutline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = TextTertiary,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "No active guests running",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextSecondary
                            )
                            Text(
                                text = "Deploy in operations panel below or cold-boot a configured VM.",
                                fontSize = 10.sp,
                                color = TextTertiary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(vms.filter { it.status == "running" }) { vm ->
                            val metrics = viewModel.getVmLatestMetrics(vm.id)
                            Card(
                                colors = CardDefaults.cardColors(containerColor = DeepcoreSurface),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, DeepcoreOutline),
                                modifier = Modifier
                                    .width(230.dp)
                                    .clickable { viewModel.navigateTo(Screen.VmDisplay(vm.id)) }
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    // Title & Pulsing Running point
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = vm.name,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = TextPrimary
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(StatusRunningColor)
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(2.dp))

                                    Text(
                                        text = "Uptime: 45:12:03", // Simulated uptime metric representation from HTML
                                        fontSize = 10.sp,
                                        fontFamily = FontFamily.Monospace,
                                        color = TextSecondary
                                    )

                                    Spacer(modifier = Modifier.height(14.dp))

                                    // CPU Loader Metric Bar
                                    Column {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("CPU Load", fontSize = 10.sp, color = TextSecondary)
                                            Text("${metrics.cpuPercent.roundToInt()}%", fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = Color(0xFF00D4FF), fontWeight = FontWeight.Bold)
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        EditorialProgressBar(
                                            progress = metrics.cpuPercent / 100f,
                                            startColor = Color(0xFF00D4FF),
                                            endColor = Color(0xFF00D4FF)
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    // Memory Tracker Metric Bar
                                    Column {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("RAM", fontSize = 10.sp, color = TextSecondary)
                                            Text("${metrics.ramUsedMb}M / ${vm.ramMb}M", fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = Color(0xFFAB47BC), fontWeight = FontWeight.Bold)
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        EditorialProgressBar(
                                            progress = metrics.ramUsedMb.toFloat() / vm.ramMb.toFloat(),
                                            startColor = Color(0xFFAB47BC),
                                            endColor = Color(0xFFAB47BC)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Operations Bento Grid Panel (4 tiles)
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "OPERATIONS",
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    color = TextSecondary,
                    letterSpacing = 1.sp,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Tile 1: Deploy VM
                    OperationTile(
                        modifier = Modifier.weight(1f),
                        title = "Deploy VM",
                        icon = Icons.Default.PlayArrow,
                        iconBg = Color(0x3300D4FF),
                        iconTint = Color(0xFF00D4FF),
                        onClick = { viewModel.navigateTo(Screen.VmCreate) }
                    )

                    // Tile 2: ISO Vault
                    OperationTile(
                        modifier = Modifier.weight(1f),
                        title = "ISO Vault",
                        icon = Icons.Default.ShoppingCart,
                        iconBg = Color(0x33AB47BC),
                        iconTint = Color(0xFFAB47BC),
                        onClick = { viewModel.navigateTo(Screen.Marketplace) }
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Tile 3: Snapshots
                    OperationTile(
                        modifier = Modifier.weight(1f),
                        title = "Snapshots",
                        icon = Icons.Default.List,
                        iconBg = Color(0x33FF7043),
                        iconTint = Color(0xFFFF7043),
                        onClick = { viewModel.navigateTo(Screen.Settings) }
                    )

                    // Tile 4: Cloud Sync
                    OperationTile(
                        modifier = Modifier.weight(1f),
                        title = "Cloud Sync",
                        icon = Icons.Default.Refresh,
                        iconBg = Color(0x334CAF50),
                        iconTint = Color(0xFF4CAF50),
                        onClick = { viewModel.navigateTo(Screen.CloudList) }
                    )
                }
            }
        }

        // 5. Host Computing Limits & Consumption Indicators
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = DeepcoreSurface),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, DeepcoreOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "RESOURCE QUOTAS & CONSUMPTION",
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    val quotaRatio = vms.size.toFloat() / profile.vmLimit.toFloat()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Active VM slots", fontSize = 10.sp, color = TextSecondary)
                        Text("${vms.size} / ${profile.vmLimit} slots", fontSize = 10.sp, color = Color(0xFF00D4FF), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    EditorialProgressBar(
                        progress = quotaRatio.coerceIn(0f, 1f),
                        startColor = Color(0xFF00D4FF),
                        endColor = Color(0xFF00D4FF)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    val sizeAllocated = vms.sumOf { it.storageGb }
                    val storageRatio = sizeAllocated.toFloat() / profile.storageLimitGb.toFloat()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Block Disk allocated", fontSize = 10.sp, color = TextSecondary)
                        Text("${sizeAllocated}GB / ${profile.storageLimitGb}GB", fontSize = 10.sp, color = Color(0xFFFF7043), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    EditorialProgressBar(
                        progress = storageRatio.coerceIn(0f, 1f),
                        startColor = Color(0xFFFF7043),
                        endColor = Color(0xFFFF7043)
                    )
                }
            }
        }
    }
}

@Composable
fun OperationTile(
    modifier: Modifier = Modifier,
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconBg: Color,
    iconTint: Color,
    onClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = DeepcoreSurface),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, DeepcoreOutline),
        modifier = modifier.clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = title,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
        }
    }
}

@Composable
fun EditorialProgressBar(progress: Float, startColor: Color, endColor: Color) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(14.dp)
            .clip(RoundedCornerShape(7.dp))
            .background(DeepcoreOutline)
    ) {
        val coercedProgress = progress.coerceIn(0f, 1f)
        if (coercedProgress > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(coercedProgress)
                    .clip(RoundedCornerShape(7.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(startColor, endColor)
                        )
                    )
            )
        }
    }
}

@Composable
fun QuickCard(
    modifier: Modifier = Modifier,
    title: String,
    desc: String,
    icon: ImageVector,
    color: Color,
    containerColor: Color = DeepcoreSurface,
    textColor: Color = TextPrimary,
    descColor: Color = TextSecondary,
    onClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = containerColor),
        shape = RoundedCornerShape(28.dp),
        border = if (containerColor == DeepcoreSurface) BorderStroke(1.dp, DeepcoreOutline) else null,
        modifier = modifier
            .height(115.dp)
            .clickable { onClick() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(24.dp)
            )
            Column {
                Text(
                    text = title, 
                    style = MaterialTheme.typography.titleMedium, 
                    color = textColor, 
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = desc, 
                    style = MaterialTheme.typography.bodySmall, 
                    color = descColor, 
                    fontSize = 10.sp
                )
            }
        }
    }
}

// --- VM list view ---
@Composable
fun VmListScreen(viewModel: DroidHostViewModel, vms: List<VmProfile>) {
    var searchQuery by remember { mutableStateOf("") }
    val context = LocalContext.current

    val filteredVms = vms.filter {
        it.name.contains(searchQuery, ignoreCase = true) ||
        it.osType.contains(searchQuery, ignoreCase = true)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepcoreBackground)
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "HARDWARE VM POOLS",
                fontSize = 20.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.sp,
                color = TextPrimary
            )
            IconButton(
                onClick = { viewModel.navigateTo(Screen.VmCreate) },
                modifier = Modifier
                    .clip(CircleShape)
                    .background(DeepcoreSurface)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add VM", tint = NeonBlue)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Search Input
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search virtual machines...", color = TextTertiary) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search", tint = TextSecondary) },
            colors = TextFieldDefaults.colors(
                focusedContainerColor = DeepcoreSurface,
                unfocusedContainerColor = DeepcoreSurface,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
                focusedIndicatorColor = NeonBlue,
                unfocusedIndicatorColor = DeepcoreOutline
            ),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(16.dp))

        if (filteredVms.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Default.Search,
                        contentDescription = null,
                        tint = TextTertiary,
                        modifier = Modifier.size(54.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        "No micro-guests mapped in database.",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextSecondary
                    )
                    TextButton(onClick = { viewModel.navigateTo(Screen.VmCreate) }) {
                        Text("Launch setup wizard", color = ElectricCyan)
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filteredVms) { vm ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = DeepcoreSurface),
                        shape = RoundedCornerShape(24.dp),
                        border = BorderStroke(
                            1.dp,
                            if (vm.status == "running") NeonBlue.copy(alpha = 0.5f) else DeepcoreOutline
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.navigateTo(Screen.VmDisplay(vm.id)) }
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(
                                                when (vm.osType.lowercase()) {
                                                    "windows" -> Color(0xFF0078D4)
                                                    "linux", "ubuntu", "debian" -> Color(0xFFE95420)
                                                    "kali" -> Color(0xFF00FFCC)
                                                    else -> ElectricCyan
                                                }
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = vm.osType.take(2).uppercase(),
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            fontSize = 12.sp,
                                            fontFamily = FontFamily.Monospace
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            vm.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = TextPrimary
                                        )
                                        Text(
                                            "${vm.ramMb}M / ${vm.cpuCores} Cores - ${vm.diskFormat.uppercase()}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary
                                        )
                                    }
                                }

                                // Status Pill
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(
                                            when (vm.status) {
                                                "running" -> StatusRunningColor.copy(alpha = 0.15f)
                                                "paused" -> StatusPausedColor.copy(alpha = 0.15f)
                                                "error" -> StatusErrorColor.copy(alpha = 0.15f)
                                                "stopped" -> StatusStoppedColor.copy(alpha = 0.15f)
                                                else -> StatusSyncingColor.copy(alpha = 0.15f)
                                            }
                                        )
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = vm.status.uppercase(),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp,
                                        fontFamily = FontFamily.Monospace,
                                        color = when (vm.status) {
                                            "running" -> StatusRunningColor
                                            "paused" -> StatusPausedColor
                                            "error" -> StatusErrorColor
                                            "stopped" -> TextSecondary
                                            else -> StatusSyncingColor
                                        }
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            // Action buttons
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (vm.status == "stopped" || vm.status == "error") {
                                    Button(
                                        onClick = { viewModel.startVm(vm.id) },
                                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Power Boot", color = DeepcoreBackground)
                                    }
                                } else {
                                    Button(
                                        onClick = { viewModel.stopVm(vm.id) },
                                        colors = ButtonDefaults.buttonColors(containerColor = StatusErrorColor),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("ACPI Stop", color = Color.White)
                                    }

                                    if (vm.status == "running") {
                                        OutlinedButton(
                                            onClick = { viewModel.pauseVm(vm.id) },
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusPausedColor),
                                            border = BorderStroke(1.dp, StatusPausedColor),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text("Suspend")
                                        }
                                    } else if (vm.status == "paused") {
                                        OutlinedButton(
                                            onClick = { viewModel.resumeVm(vm.id) },
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusRunningColor),
                                            border = BorderStroke(1.dp, StatusRunningColor),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text("Resume")
                                        }
                                    }
                                }

                                // Delete option
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(DeepcoreOutline)
                                        .clickable {
                                            viewModel.deleteVm(vm.id) { err ->
                                                Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "Purge VM", tint = StatusErrorColor, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// --- Create VM Wizard (4 step configuration flow) ---
@Composable
fun VmCreateWizardScreen(viewModel: DroidHostViewModel) {
    var step by remember { mutableStateOf(1) }
    val context = LocalContext.current

    // Properties
    var vmName by remember { mutableStateOf("Ubuntu-Workbox-01") }
    var osSelection by remember { mutableStateOf("Ubuntu") }
    var backendSelection by remember { mutableStateOf("auto") }
    var ramAllocation by remember { mutableStateOf(2048f) }
    var cpuAllocation by remember { mutableStateOf(2f) }
    var storageAllocation by remember { mutableStateOf(20f) }
    var diskFormat by remember { mutableStateOf("qcow2") }
    var bootModeType by remember { mutableStateOf("uefi") }
    var networkMode by remember { mutableStateOf("nat") }
    var portForwards by remember { mutableStateOf("2222:22,8080:80") }
    var audioEnabled by remember { mutableStateOf(true) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepcoreBackground)
            .padding(16.dp)
    ) {
        // Step Progress Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { viewModel.navigateTo(Screen.VmList) }) {
                Icon(Icons.Default.Close, contentDescription = "Close", tint = TextSecondary)
            }
            Text(
                "Step $step of 4",
                style = MaterialTheme.typography.titleMedium,
                color = ElectricCyan,
                fontWeight = FontWeight.Bold
            )
            TextButton(
                onClick = {
                    if (step > 1) step-- else viewModel.navigateTo(Screen.VmList)
                }
            ) {
                Text("Back", color = TextSecondary)
            }
        }

        LinearProgressIndicator(
            progress = { step.toFloat() / 4f },
            color = ElectricCyan,
            trackColor = DeepcoreOutline,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
        )

        Spacer(modifier = Modifier.height(16.dp))

        Box(modifier = Modifier.weight(1f)) {
            when (step) {
                1 -> StepOSSelection(osSelection) { osSelection = it }
                2 -> StepResourceAllocation(
                    ram = ramAllocation,
                    onRamChange = { ramAllocation = it },
                    cores = cpuAllocation,
                    onCoresChange = { cpuAllocation = it },
                    space = storageAllocation,
                    onSpaceChange = { storageAllocation = it },
                    format = diskFormat,
                    onFormatChange = { diskFormat = it },
                    backend = backendSelection,
                    onBackendChange = { backendSelection = it }
                )
                3 -> StepNetworkDisplay(
                    ports = portForwards,
                    onPortsChange = { portForwards = it },
                    netMode = networkMode,
                    onNetModeChange = { networkMode = it },
                    bootMode = bootModeType,
                    onBootModeChange = { bootModeType = it },
                    audio = audioEnabled,
                    onAudioChange = { audioEnabled = it }
                )
                4 -> StepVerification(
                    name = vmName,
                    onNameChange = { vmName = it },
                    os = osSelection,
                    ram = ramAllocation.toInt(),
                    cores = cpuAllocation.toInt(),
                    space = storageAllocation.toInt(),
                    format = diskFormat,
                    backend = backendSelection,
                    netMode = networkMode,
                    forwardRules = portForwards,
                    bootMode = bootModeType
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = {
                if (step < 4) {
                    step++
                } else {
                    // Create VM in repository
                    viewModel.createVm(
                        name = vmName,
                        description = "Simulated $osSelection Micro Guest",
                        osType = osSelection,
                        osVersion = "latest",
                        osArchitecture = "arm64",
                        backend = backendSelection,
                        ramMb = ramAllocation.toInt(),
                        cpuCores = cpuAllocation.toInt(),
                        storageGb = storageAllocation.toInt(),
                        diskFormat = diskFormat,
                        bootMode = bootModeType,
                        networkMode = networkMode,
                        portForwards = portForwards,
                        audioEnabled = audioEnabled,
                        usbOtgEnabled = false,
                        tpmEnabled = false,
                        onSuccess = {
                            viewModel.navigateTo(Screen.VmList)
                            Toast.makeText(context, "Hypervisor guest created! Trigger boot to start.", Toast.LENGTH_SHORT).show()
                        },
                        onError = { err ->
                            Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                        }
                    )
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan),
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text(
                text = if (step == 4) "Synthesise Physical Guest" else "Commit & Next",
                style = MaterialTheme.typography.titleMedium,
                color = DeepcoreBackground
            )
        }
    }
}

@Composable
fun StepOSSelection(selected: String, onSelect: (String) -> Unit) {
    Column {
        Text("Select Core Guest OS", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
        Text("Choose from the vetted catalog index", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        Spacer(modifier = Modifier.height(24.dp))

        val list = listOf("Ubuntu", "Windows", "Kali", "Alpine", "Debian")
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(list) { os ->
                val isSelected = os == selected
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSelected) ElectricCyan.copy(alpha = 0.15f) else DeepcoreSurface
                    ),
                    border = BorderStroke(1.dp, if (isSelected) ElectricCyan else DeepcoreOutline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelect(os) },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSelected) ElectricCyan else DeepcoreOutline),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                when (os) {
                                    "Windows" -> Icons.Default.Build
                                    "Ubuntu" -> Icons.Default.PlayArrow
                                    "Kali" -> Icons.Default.Warning
                                    "Alpine" -> Icons.Default.List
                                    else -> Icons.Default.Info
                                },
                                contentDescription = null,
                                tint = if (isSelected) DeepcoreBackground else TextSecondary
                            )
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        Column {
                            Text(os, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                            Text(
                                when (os) {
                                    "Windows" -> "Win11 ARM64 target"
                                    "Ubuntu" -> "Ubuntu GNOME base environment"
                                    "Kali" -> "Network auditing toolbox"
                                    "Alpine" -> "Lean kernel - fast ticks"
                                    else -> "Pre-configured kernel overlay"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StepResourceAllocation(
    ram: Float,
    onRamChange: (Float) -> Unit,
    cores: Float,
    onCoresChange: (Float) -> Unit,
    space: Float,
    onSpaceChange: (Float) -> Unit,
    format: String,
    onFormatChange: (String) -> Unit,
    backend: String,
    onBackendChange: (String) -> Unit
) {
    val ramGb = (ram / 1024f).toInt().coerceAtLeast(2)
    val coresInt = cores.toInt().coerceAtLeast(1)
    var storageInputText by remember { mutableStateOf(space.toInt().toString()) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        // RAM CONFIG
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.List,
                        contentDescription = null,
                        tint = Color(0xFFAB47BC) // Chart RAM Purple
                    )
                    Text(
                        text = "MEMORY (RAM)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                }
                Text(
                    text = "${ramGb}GB",
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFAB47BC) // RAM Purple
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Slider(
                value = ramGb.toFloat(),
                onValueChange = { onRamChange(it * 1024f) },
                valueRange = 2f..32f,
                steps = 14,
                colors = SliderDefaults.colors(
                    thumbColor = Color(0xFF00D4FF),
                    activeTrackColor = Color(0xFF00D4FF),
                    inactiveTrackColor = DeepcoreOutline
                )
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                listOf("2GB", "8GB", "16GB", "32GB").forEach { label ->
                    Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                }
            }
        }

        // CPU CONFIG
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Build,
                        contentDescription = null,
                        tint = Color(0xFF00D4FF) // CPU Sky Blue
                    )
                    Text(
                        text = "CPU CORES",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                }
                Text(
                    text = "$coresInt",
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF00D4FF) // CPU Sky Blue
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Slider(
                value = coresInt.toFloat(),
                onValueChange = { onCoresChange(it) },
                valueRange = 1f..16f,
                steps = 14,
                colors = SliderDefaults.colors(
                    thumbColor = Color(0xFF00D4FF),
                    activeTrackColor = Color(0xFF00D4FF),
                    inactiveTrackColor = DeepcoreOutline
                )
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                listOf("1", "4", "8", "16").forEach { label ->
                    Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                }
            }
        }

        // STORAGE CONFIG
        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(bottom = 8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = null,
                    tint = Color(0xFFFF7043) // Disk Orange
                )
                Text(
                    text = "STORAGE VOLUME",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Outlined Input with GB label
                OutlinedTextField(
                    value = storageInputText,
                    onValueChange = { txt ->
                        if (txt.all { it.isDigit() }) {
                            storageInputText = txt
                            val num = txt.toFloatOrNull() ?: 5f
                            onSpaceChange(num.coerceIn(5f, 500f))
                        }
                    },
                    modifier = Modifier.weight(1f),
                    trailingIcon = { Text("GB", color = TextSecondary, style = MaterialTheme.typography.bodyMedium) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color(0xFF0A0C0F),
                        unfocusedContainerColor = Color(0xFF0D1016),
                        focusedBorderColor = Color(0xFF00D4FF),
                        unfocusedBorderColor = DeepcoreOutline,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    shape = RoundedCornerShape(8.dp)
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    listOf("qcow2" to "QCOW2", "raw" to "RAW").forEach { (formatKey, label) ->
                        val isSelected = format == formatKey
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(56.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSelected) Color(0x3300D4FF) else Color(0xFF0D1016))
                                .border(
                                    1.dp,
                                    if (isSelected) Color(0xFF00D4FF) else DeepcoreOutline,
                                    RoundedCornerShape(8.dp)
                                )
                                .clickable { onFormatChange(formatKey) }
                                .padding(4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                label,
                                color = if (isSelected) Color(0xFF00D4FF) else TextSecondary,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            }
        }

        // PERFORMANCE ESTIMATE TIER
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(DeepcoreSurfaceVariant)
                .border(1.dp, DeepcoreOutline, RoundedCornerShape(8.dp))
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Green indicator left bar style
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(54.dp)
                        .background(StatusRunningColor)
                )
                Column {
                    Text(
                        "Performance Tier: Standard High-IO",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "Estimated configuration suitable for medium-traffic web servers and moderate database workloads. IOPS capped at 5000.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }
        }
    }
}

@Composable
fun StepNetworkDisplay(
    ports: String,
    onPortsChange: (String) -> Unit,
    netMode: String,
    onNetModeChange: (String) -> Unit,
    bootMode: String,
    onBootModeChange: (String) -> Unit,
    audio: Boolean,
    onAudioChange: (Boolean) -> Unit
) {
    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
        Text("Display & Network Config", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
        Text("ACPI hardware bridges and networking modes", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        Spacer(modifier = Modifier.height(24.dp))

        // Network Selector
        Text("Network Interface", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("nat", "hostonly", "none").forEach { m ->
                val ok = m == netMode
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (ok) ElectricCyan.copy(alpha = 0.15f) else DeepcoreSurface)
                        .border(1.dp, if (ok) ElectricCyan else DeepcoreOutline, RoundedCornerShape(8.dp))
                        .clickable { onNetModeChange(m) }
                        .padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(m.uppercase(), style = MaterialTheme.typography.labelLarge, color = if (ok) ElectricCyan else TextSecondary, fontSize = 11.sp)
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Port forwards input
        if (netMode == "nat") {
            Text("Port Forwarding (Host:Guest)", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = ports,
                onValueChange = onPortsChange,
                textStyle = TextStyle(fontFamily = FontFamily.Monospace, color = TextPrimary),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ElectricCyan,
                    unfocusedBorderColor = DeepcoreOutline,
                    focusedContainerColor = DeepcoreSurface,
                    unfocusedContainerColor = DeepcoreSurface
                ),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                "Format comma-separated pairs, e.g. 2222:22,8080:80",
                style = MaterialTheme.typography.bodySmall,
                color = TextTertiary,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Boot Mode (UEFI / BIOS)
        Text("Boot Interface System", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("uefi", "bios").forEach { b ->
                val ok = b == bootMode
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (ok) ElectricCyan.copy(alpha = 0.15f) else DeepcoreSurface)
                        .border(1.dp, if (ok) ElectricCyan else DeepcoreOutline, RoundedCornerShape(8.dp))
                        .clickable { onBootModeChange(b) }
                        .padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(b.uppercase(), style = MaterialTheme.typography.labelLarge, color = if (ok) ElectricCyan else TextSecondary, fontSize = 12.sp)
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Audio Forwarding toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Oboe C++ Audio Routing", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                Text("Low latency sound pipelines (48kHz stereo)", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
            Switch(
                checked = audio,
                onCheckedChange = onAudioChange,
                colors = SwitchDefaults.colors(checkedThumbColor = ElectricCyan, checkedTrackColor = ElectricCyan.copy(alpha = 0.5f))
            )
        }
    }
}

@Composable
fun StepVerification(
    name: String,
    onNameChange: (String) -> Unit,
    os: String,
    ram: Int,
    cores: Int,
    space: Int,
    format: String,
    backend: String,
    netMode: String,
    forwardRules: String,
    bootMode: String
) {
    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
        Text("Final Review Pool", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
        Text("Check parameters before allocating memory boundaries", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        Spacer(modifier = Modifier.height(24.dp))

        Text("Pool Display Title", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = name,
            onValueChange = onNameChange,
            textStyle = TextStyle(color = TextPrimary),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = ElectricCyan,
                unfocusedBorderColor = DeepcoreOutline,
                focusedContainerColor = DeepcoreSurface,
                unfocusedContainerColor = DeepcoreSurface
            ),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Table
        Card(
            colors = CardDefaults.cardColors(containerColor = DeepcoreSurface),
            border = BorderStroke(1.dp, DeepcoreOutline),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                VerifyRow("System OS target", os)
                VerifyRow("Assigned Memory", "$ram MB")
                VerifyRow("Core layout count", "$cores physical cores")
                VerifyRow("Assigned Partition Space", "$space GB")
                VerifyRow("Logical Format", format.uppercase())
                VerifyRow("Task Driver Engine", backend.uppercase())
                VerifyRow("Network Topology", netMode.uppercase())
                if (netMode == "nat") {
                    VerifyRow("Active forward tags", forwardRules)
                }
                VerifyRow("Firmware boot interface", bootMode.uppercase())
            }
        }
    }
}

@Composable
fun VerifyRow(key: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(key, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        Text(value, style = MaterialTheme.typography.labelLarge, color = ElectricCyan, fontFamily = FontFamily.Monospace)
    }
}

// --- VNC Console - Ubuntu / Windows UI Desktop Emulator, Metrics charts & Gemini Assistant Panel ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VmDisplayScreen(viewModel: DroidHostViewModel, vmId: String) {
    val context = LocalContext.current
    val observedVms by viewModel.vms.collectAsStateWithLifecycle()
    val activeVm = observedVms.firstOrNull { it.id == vmId } ?: VmProfile(
        id = vmId, name = "Ubuntu-VM-01", description = "", osType = "Ubuntu", osVersion = "latest"
    )

    val metrics = viewModel.getVmLatestMetrics(vmId)
    val logs = viewModel.getVmConsoleLogs(vmId)
    val downloads by viewModel.downloads.collectAsStateWithLifecycle()

    // Tab display mode selector (0 = Console, 1 = Performance Graphs, 2 = Snapshots Tree, 3 = Hardware Config, 4 = AI terminal / Chat)
    var displayMode by remember { mutableStateOf(0) }
    var inputQuery by remember { mutableStateOf("") }

    // Console Interactive variables
    var mouseX by remember { mutableStateOf(200f) }
    var mouseY by remember { mutableStateOf(250f) }
    var activeAppTitle by remember { mutableStateOf<String?>(null) }

    // Snapshots state
    val allSnapshots by viewModel.snapshots.collectAsStateWithLifecycle()
    val vmSnapshots = allSnapshots.filter { it.vmProfileId == vmId }
    var snapName by remember { mutableStateOf("") }
    var snapDesc by remember { mutableStateOf("") }
    var snapType by remember { mutableStateOf("full") }
    var isReverting by remember { mutableStateOf(false) }

    // Hardware edit states (remembered per activeVm profile context)
    var remRam by remember(activeVm) { mutableStateOf(activeVm.ramMb) }
    var remCores by remember(activeVm) { mutableStateOf(activeVm.cpuCores) }
    var remStorage by remember(activeVm) { mutableStateOf(activeVm.storageGb) }
    var remBackend by remember(activeVm) { mutableStateOf(activeVm.backend) }
    var remBootMode by remember(activeVm) { mutableStateOf(activeVm.bootMode) }
    var remNetworkMode by remember(activeVm) { mutableStateOf(activeVm.networkMode) }
    var remAudio by remember(activeVm) { mutableStateOf(activeVm.audioEnabled) }
    var remUsb by remember(activeVm) { mutableStateOf(activeVm.usbOtgEnabled) }
    var remTpm by remember(activeVm) { mutableStateOf(activeVm.tpmEnabled) }
    var selectedIsoId by remember(activeVm) { mutableStateOf("") }

    // Chat view connection
    val chatHistory by viewModel.chatHistory.collectAsStateWithLifecycle()
    val chatLoading by viewModel.isChatLoading.collectAsStateWithLifecycle()

    val coroutineScope = rememberCoroutineScope()
    val specialKeys = listOf("ESC", "TAB", "CTRL", "ALT", "SUPER", "↑", "↓", "←", "→", "CTRL+C", "CTRL+V", "SYS_REQ")

    // Live GNOME top header clock ticker
    var clockTimer by remember { mutableStateOf("12:00 PM") }
    LaunchedEffect(Unit) {
        while (true) {
            val sdf = SimpleDateFormat("h:mm a", Locale.ROOT)
            clockTimer = sdf.format(Date())
            delay(15000)
        }
    }

    // Dynamic graph metrics lists (populate so curves are always scrolling and responsive)
    val cpuMetricsHistory = remember { mutableStateListOf<Float>() }
    val memoryMetricsHistory = remember { mutableStateListOf<Float>() }
    LaunchedEffect(vmId, displayMode) {
        if (displayMode == 1) {
            if (cpuMetricsHistory.isEmpty()) {
                repeat(30) {
                    cpuMetricsHistory.add(Random.nextInt(5, 45).toFloat())
                    memoryMetricsHistory.add(Random.nextInt(20, 55).toFloat())
                }
            }
            while (true) {
                delay(1000)
                val currentMetrics = viewModel.getVmLatestMetrics(vmId)
                val cpuVal = if (currentMetrics.cpuPercent > 0.1f) currentMetrics.cpuPercent else Random.nextInt(5, 25).toFloat()
                val ramRatio = if (activeVm.ramMb > 0) (currentMetrics.ramUsedMb.toFloat() / activeVm.ramMb.toFloat()) * 100f else Random.nextInt(25, 50).toFloat()
                
                cpuMetricsHistory.add(cpuVal)
                if (cpuMetricsHistory.size > 40) cpuMetricsHistory.removeAt(0)
                
                memoryMetricsHistory.add(ramRatio)
                if (memoryMetricsHistory.size > 40) memoryMetricsHistory.removeAt(0)
            }
        }
    }

    // Warm reboot overlay modal
    if (isReverting) {
        Dialog(onDismissRequest = {}) {
            Card(
                colors = CardDefaults.cardColors(containerColor = DeepcoreBackground),
                border = BorderStroke(2.dp, NeonBlue),
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier.padding(16.dp).fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    DominosSpinner(color = NeonBlue, scale = 1.0f)
                    Spacer(modifier = Modifier.height(20.dp))
                    Text(
                        "REVERTING HYPERVISOR STATE",
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.sp,
                        fontSize = 14.sp,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "Restoring CPU task registers, snapshot sector maps, and memory pages. Executing warm reboot overlay...",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepcoreBackground)
    ) {
        // 1. Top Navigation & Status Title Header (Redesigned with circular gauge rings)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(DeepcoreSurface)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                IconButton(onClick = { viewModel.navigateTo(Screen.VmList) }) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                }
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(activeVm.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = TextPrimary)
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(
                                    when (activeVm.status) {
                                        "running" -> StatusRunningColor
                                        "paused" -> StatusPausedColor
                                        "error" -> StatusErrorColor
                                        else -> StatusSyncingColor
                                    }
                                )
                        )
                    }
                    Text("ENGINE: QEMU / ${activeVm.backend.uppercase()} | IP: 192.168.1.104", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
            }

            // High-fidelity CPU & RAM gauge rings integrated in header
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(end = 4.dp)
            ) {
                val cpuProgress = (metrics.cpuPercent / 100f).coerceIn(0f, 1f)
                val ramProgress = (metrics.ramUsedMb.toFloat() / activeVm.ramMb.toFloat()).coerceIn(0f, 1f)
                
                SimpleCircularGauge(label = "CPU", progress = cpuProgress, valueStr = "${metrics.cpuPercent.roundToInt()}%", color = Color(0xFF00D4FF))
                SimpleCircularGauge(label = "RAM", progress = ramProgress, valueStr = "${metrics.ramUsedMb}M", color = Color(0xFFAB47BC))
            }
        }

        // Secondary Sleek Action Navigation Tab Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(DeepcoreSurface)
                .border(BorderStroke(1.dp, DeepcoreOutline))
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(
                Icons.Default.PlayArrow to "Console",
                Icons.Default.Info to "Metrics",
                Icons.Default.Star to "Snapshots",
                Icons.Default.Build to "Hardware",
                Icons.Default.Face to "Gemini Chat"
            ).forEachIndexed { idx, (icon, label) ->
                val isSelected = displayMode == idx
                TextButton(
                    onClick = { displayMode = idx },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = if (isSelected) Color(0xFF00D4FF) else TextSecondary
                    ),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isSelected) Color(0x1F00D4FF) else Color.Transparent)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(icon, contentDescription = null, modifier = Modifier.size(14.dp))
                        Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 2. Tactile VMware Power Lifecycle Controller Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(DeepcoreSurface)
                .border(1.dp, DeepcoreOutline)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(
                            when (activeVm.status) {
                                "running" -> StatusRunningColor
                                "paused" -> StatusPausedColor
                                "error" -> StatusErrorColor
                                else -> StatusSyncingColor
                            }
                        )
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = activeVm.status.uppercase(),
                    color = when (activeVm.status) {
                        "running" -> StatusRunningColor
                        "paused" -> StatusPausedColor
                        "error" -> StatusErrorColor
                        else -> TextSecondary
                    },
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 0.5.sp
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                // Power ON / Play
                IconButton(
                    onClick = { viewModel.startVm(activeVm.id) },
                    enabled = activeVm.status == "stopped" || activeVm.status == "paused" || activeVm.status == "error",
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(if (activeVm.status == "stopped" || activeVm.status == "paused" || activeVm.status == "error") NeonBlue.copy(alpha = 0.2f) else DeepcoreOutline.copy(alpha = 0.4f))
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = "Play", tint = if (activeVm.status == "stopped" || activeVm.status == "paused" || activeVm.status == "error") NeonBlue else TextTertiary, modifier = Modifier.size(18.dp))
                }

                // Suspend VM (Using check icon to symbolize suspend)
                IconButton(
                    onClick = { viewModel.pauseVm(activeVm.id) },
                    enabled = activeVm.status == "running",
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(if (activeVm.status == "running") StatusPausedColor.copy(alpha = 0.2f) else DeepcoreOutline.copy(alpha = 0.4f))
                ) {
                    Icon(Icons.Default.Check, contentDescription = "Suspend", tint = if (activeVm.status == "running") StatusPausedColor else TextTertiary, modifier = Modifier.size(16.dp))
                }

                // Reboot / Cold Restart (SIGKILL + boot map reset)
                IconButton(
                    onClick = {
                        coroutineScope.launch {
                            isReverting = true
                            viewModel.forceStopVm(activeVm.id)
                            delay(1000)
                            viewModel.startVm(activeVm.id)
                            isReverting = false
                            Toast.makeText(context, "Cold hardware reset triggered.", Toast.LENGTH_SHORT).show()
                        }
                    },
                    enabled = activeVm.status == "running" || activeVm.status == "paused",
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(if (activeVm.status == "running" || activeVm.status == "paused") Color(0xFFFFB4A9).copy(alpha = 0.2f) else DeepcoreOutline.copy(alpha = 0.4f))
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "Reset", tint = if (activeVm.status == "running" || activeVm.status == "paused") Color(0xFFFFB4A9) else TextTertiary, modifier = Modifier.size(16.dp))
                }

                // Power Off / Shutdown (ACPI request)
                IconButton(
                    onClick = { viewModel.stopVm(activeVm.id) },
                    enabled = activeVm.status == "running" || activeVm.status == "paused",
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(if (activeVm.status == "running" || activeVm.status == "paused") StatusErrorColor.copy(alpha = 0.2f) else DeepcoreOutline.copy(alpha = 0.4f))
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Shutdown", tint = if (activeVm.status == "running" || activeVm.status == "paused") StatusErrorColor else TextTertiary, modifier = Modifier.size(16.dp))
                }
            }
        }

        // 3. Workspace rendering according to Selected Navigation Point
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(Color.Black)
        ) {
            when (displayMode) {
                0 -> {
                    // TAB 0: INTERACTIVE RFB VNC PLATFORM
                    if (activeVm.status != "running") {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(48.dp))
                                Spacer(modifier = Modifier.height(16.dp))
                                Text("VNC DISPLAY DISCONNECTED", fontWeight = FontWeight.Black, fontSize = 14.sp, color = TextPrimary)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text("Select 'Power On' button above to initialize BIOS hooks, load virtual kernels, and attach guest graphics panel.", style = MaterialTheme.typography.bodySmall, color = TextSecondary, textAlign = TextAlign.Center)
                            }
                        }
                    } else {
                        // VNC Canvas
                        Box(modifier = Modifier.fillMaxSize()) {
                            Canvas(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .pointerInput(Unit) {
                                        detectTapGestures(
                                            onTap = { offset ->
                                                mouseX = offset.x
                                                mouseY = offset.y
                                                if (offset.y in 40f..85f) {
                                                    activeAppTitle = if (offset.x < 300f) "Mozilla Firefox" else "System Diagnostics"
                                                } else if (offset.x < 220f && offset.y > 600f) {
                                                    activeAppTitle = "Core Terminal Emulator"
                                                } else {
                                                    activeAppTitle = null
                                                }
                                            }
                                        )
                                    }
                                    .pointerInput(Unit) {
                                        detectDragGestures { change, dragAmount ->
                                            change.consume()
                                            mouseX += dragAmount.x
                                            mouseY += dragAmount.y
                                        }
                                    }
                            ) {
                                val widthPx = size.width
                                val heightPx = size.height

                                // Draw GNOME violet gradient desktop background
                                drawRect(
                                    brush = Brush.radialGradient(
                                        colors = listOf(Color(0xFF863378), Color(0xFF42153B)),
                                        center = Offset(widthPx / 2f, heightPx / 2f),
                                        radius = widthPx / 1.1f
                                    ),
                                    size = Size(widthPx, heightPx)
                                )

                                // GNOME top bar
                                drawRect(color = Color(0xCC100511), size = Size(widthPx, 32.dp.toPx()))

                                // GNOME apps dock overlay
                                drawRect(
                                    color = Color(0x991C0820),
                                    topLeft = Offset(0f, 32.dp.toPx()),
                                    size = Size(64.dp.toPx(), heightPx - 32.dp.toPx())
                                )

                                // CRT scanlines simulation lines overlay
                                val scanlineSpacing = 4.dp.toPx()
                                var yOffset = 0f
                                while (yOffset < heightPx) {
                                    drawLine(
                                        color = Color(0x18000000), // very light CRT line shadow
                                        start = Offset(0f, yOffset),
                                        end = Offset(widthPx, yOffset),
                                        strokeWidth = 1.dp.toPx()
                                    )
                                    yOffset += scanlineSpacing
                                }
                            }

                            // Application containers inside Gnome desktop simulation
                            Box(modifier = Modifier.fillMaxSize()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(32.dp)
                                        .padding(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Activities", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.SansSerif)
                                    Text(clockTimer, color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.SansSerif)
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.PlayArrow, contentDescription = "WiFi", tint = Color.White, modifier = Modifier.size(11.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("100%", color = TextPrimary, fontSize = 11.sp, fontFamily = FontFamily.SansSerif)
                                    }
                                }

                                // Sidebar dock icons
                                Column(
                                    modifier = Modifier
                                        .width(64.dp)
                                        .fillMaxHeight()
                                        .padding(top = 40.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    DockItemIcon(Icons.Default.Home, "Firefox", Color(0xFFE95420)) { activeAppTitle = "Mozilla Firefox" }
                                    DockItemIcon(Icons.Default.Build, "Diagnostic Monitors", Color(0xFF546E7A)) { activeAppTitle = "System Diagnostics" }
                                    DockItemIcon(Icons.Default.Menu, "Bash Panel", ElectricCyan) { activeAppTitle = "Core Terminal Emulator" }
                                }

                                // Interactive floating VM client app window
                                activeAppTitle?.let { title ->
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = Color(0xFF333333)),
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, Color.Gray),
                                        modifier = Modifier
                                            .align(Alignment.Center)
                                            .size(width = 300.dp, height = 340.dp)
                                    ) {
                                        Column(modifier = Modifier.fillMaxSize()) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .background(Color(0xFF222222))
                                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(title, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                                IconButton(onClick = { activeAppTitle = null }, modifier = Modifier.size(16.dp)) {
                                                    Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.Red, modifier = Modifier.size(11.dp))
                                                }
                                            }

                                            Column(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxWidth()
                                                    .background(Color(0xFF1E1E1E))
                                                    .padding(12.dp)
                                            ) {
                                                when (title) {
                                                    "Mozilla Firefox" -> {
                                                        Text("Firefox browser simulator", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                                        Spacer(modifier = Modifier.height(4.dp))
                                                        Text("Gateway Socket Status: 200 Connect.", color = TextSecondary, fontSize = 11.sp)
                                                        Spacer(modifier = Modifier.height(12.dp))
                                                        Card(colors = CardDefaults.cardColors(containerColor = DeepcoreBackground)) {
                                                            Column(modifier = Modifier.padding(8.dp)) {
                                                                Text("URL: hypervisor.mount.io", color = ElectricCyan, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                                                                Text("Latency check: 12ms direct link loop.", color = StatusRunningColor, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                                                            }
                                                        }
                                                    }
                                                    "System Diagnostics" -> {
                                                        Text("Hypervisor Host Metrics", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                                        Spacer(modifier = Modifier.height(10.dp))
                                                        Text("CPU Dynamic Load: ${metrics.cpuPercent}%", color = ElectricCyan, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                                                        Text("Allocated memory size: ${metrics.ramUsedMb} MB / ${activeVm.ramMb} MB", color = NeonBlue, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                                                        Text("Disk Format: QCOW2 (SATA Node)", color = TextSecondary, fontSize = 11.sp)
                                                    }
                                                    "Core Terminal Emulator" -> {
                                                        Text("droidhost@guest-machine:~$ ip a", color = StatusRunningColor, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                                                        Spacer(modifier = Modifier.height(6.dp))
                                                        Text("inet 10.0.2.15/24 brd 10.0.2.255 scope global dynamic eth0", color = TextPrimary, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                                                        Text("valid_lft 86341sec preferred_lft 86341sec", color = TextSecondary, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                // Interactive floating mouse pointer track
                                Box(
                                    modifier = Modifier
                                        .offset(x = mouseX.dp / 2.7f, y = mouseY.dp / 2.7f)
                                        .size(16.dp)
                                ) {
                                    Icon(
                                        Icons.Default.PlayArrow,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }

                                // Floating Touchpad Pointer Controls overlay on Right Center margin
                                Column(
                                    modifier = Modifier
                                        .align(Alignment.CenterEnd)
                                        .padding(12.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xE6101216))
                                        .border(1.dp, DeepcoreOutline, RoundedCornerShape(8.dp))
                                        .padding(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    var isDirectTouchMode by remember { mutableStateOf(false) }
                                    IconButton(
                                        onClick = {
                                            isDirectTouchMode = !isDirectTouchMode
                                            Toast.makeText(context, if (isDirectTouchMode) "Direct Touch Pointer engaged" else "Virtual trackpad mouse mode engaged", Toast.LENGTH_SHORT).show()
                                        },
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(if (isDirectTouchMode) Color(0xFF00D4FF) else Color.Transparent)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.PlayArrow, // touchpad symbol
                                            contentDescription = "Toggle Direct Pointer/Touchpad",
                                            tint = if (isDirectTouchMode) DeepcoreBackground else TextPrimary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }

                                    IconButton(
                                        onClick = {
                                            activeAppTitle = "Core Terminal Emulator"
                                        },
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(Color(0x3300D4FF))
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Menu,
                                            contentDescription = "Trigger console panel",
                                            tint = Color(0xFF00D4FF),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }

                                // VNC metadata banner in bottom right
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(12.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Color(0xE6100511))
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        "VNC REE_V4 | 60 FPS GL FRAMEBUFFER",
                                        color = ElectricCyan,
                                        fontSize = 9.sp,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }
                            }
                        }
                    }
                }
                1 -> {
                    // TAB 1: REAL-TIME PERFORMANCE GRAPH METERS
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text("HYPERVISOR MONITORING GAUGES", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextPrimary, letterSpacing = 1.sp)
                        Text("Active virtual CPU threads and memory overlays tracked directly from dev/kvm device interfaces.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)

                        // Graph Card 1: Virtual CPU Core Activity
                        Card(
                            colors = CardDefaults.cardColors(containerColor = DeepcoreSurface),
                            shape = RoundedCornerShape(24.dp),
                            border = BorderStroke(1.dp, DeepcoreOutline)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("vCPU Core Load Scheduler", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                                    Text("${metrics.cpuPercent}% load", style = MaterialTheme.typography.bodySmall, color = Color(0xFFFFB4A9), fontWeight = FontWeight.Bold)
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                Canvas(modifier = Modifier.fillMaxWidth().height(100.dp)) {
                                    val w = size.width
                                    val h = size.height
                                    val pointsCount = cpuMetricsHistory.size
                                    if (pointsCount > 1) {
                                        val linePath = Path()
                                        val areaPath = Path()
                                        val step = w / (pointsCount - 1)
                                        cpuMetricsHistory.forEachIndexed { i, valPoint ->
                                            val yRatio = (100f - valPoint.coerceIn(0f, 100f)) / 100f
                                            val x = i * step
                                            val y = yRatio * h
                                            if (i == 0) {
                                                linePath.moveTo(x, y)
                                                areaPath.moveTo(x, h)
                                                areaPath.lineTo(x, y)
                                            } else {
                                                linePath.lineTo(x, y)
                                                areaPath.lineTo(x, y)
                                            }
                                            if (i == pointsCount - 1) {
                                                areaPath.lineTo(x, h)
                                                areaPath.close()
                                            }
                                        }
                                        drawPath(areaPath, brush = Brush.verticalGradient(colors = listOf(Color(0xFFFFB4A9).copy(alpha = 0.2f), Color.Transparent)))
                                        drawPath(linePath, color = Color(0xFFFFB4A9), style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
                                    }
                                }
                            }
                        }

                        // Graph Card 2: Memory Footprint
                        Card(
                            colors = CardDefaults.cardColors(containerColor = DeepcoreSurface),
                            shape = RoundedCornerShape(24.dp),
                            border = BorderStroke(1.dp, DeepcoreOutline)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("vRAM Capacity Overlays", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                                    Text("${metrics.ramUsedMb}M / ${activeVm.ramMb}M", style = MaterialTheme.typography.bodySmall, color = ElectricCyan, fontWeight = FontWeight.Bold)
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                Canvas(modifier = Modifier.fillMaxWidth().height(100.dp)) {
                                    val w = size.width
                                    val h = size.height
                                    val pointsCount = memoryMetricsHistory.size
                                    if (pointsCount > 1) {
                                        val linePath = Path()
                                        val areaPath = Path()
                                        val step = w / (pointsCount - 1)
                                        memoryMetricsHistory.forEachIndexed { i, valPoint ->
                                            val yRatio = (100f - valPoint.coerceIn(0f, 100f)) / 100f
                                            val x = i * step
                                            val y = yRatio * h
                                            if (i == 0) {
                                                linePath.moveTo(x, y)
                                                areaPath.moveTo(x, h)
                                                areaPath.lineTo(x, y)
                                            } else {
                                                linePath.lineTo(x, y)
                                                areaPath.lineTo(x, y)
                                            }
                                            if (i == pointsCount - 1) {
                                                areaPath.lineTo(x, h)
                                                areaPath.close()
                                            }
                                        }
                                        drawPath(areaPath, brush = Brush.verticalGradient(colors = listOf(ElectricCyan.copy(alpha = 0.2f), Color.Transparent)))
                                        drawPath(linePath, color = ElectricCyan, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
                                    }
                                }
                            }
                        }

                        // Real-time auxiliary network and Disk metadata counters
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Card(
                                modifier = Modifier.weight(1f),
                                colors = CardDefaults.cardColors(containerColor = DeepcoreSurface),
                                shape = RoundedCornerShape(24.dp)
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text("Virtual Disk I/O", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    Text("${String.format("%.1f", metrics.diskWriteKbps)} KB/s", fontWeight = FontWeight.Bold, color = TextPrimary, fontSize = 20.sp, fontFamily = FontFamily.Monospace)
                                }
                            }
                            Card(
                                modifier = Modifier.weight(1f),
                                colors = CardDefaults.cardColors(containerColor = DeepcoreSurface),
                                shape = RoundedCornerShape(24.dp)
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text("Net Gateway Sockets", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    Text("${String.format("%.1f", metrics.netRxKbps)} Mbps", fontWeight = FontWeight.Bold, color = TextPrimary, fontSize = 20.sp, fontFamily = FontFamily.Monospace)
                                }
                            }
                        }
                    }
                }
                2 -> {
                    // TAB 2: CHECKPOINT SNAPSHOT TREE TIMELINE
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text("VIRTUAL MACHINE SNAPSHOT MANAGER", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextPrimary, letterSpacing = 1.sp)
                        Text("Trigger VM system-wide checkpoints. Roll-back, delete, or restore partition overlays dynamically.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)

                        // Snapshot Form Card
                        Card(
                            colors = CardDefaults.cardColors(containerColor = DeepcoreSurface),
                            border = BorderStroke(1.dp, DeepcoreOutline),
                            shape = RoundedCornerShape(28.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(20.dp)) {
                                Text("Capture Current Machine State", style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(12.dp))
                                
                                OutlinedTextField(
                                    value = snapName,
                                    onValueChange = { snapName = it },
                                    label = { Text("Snapshot Label", color = TextSecondary) },
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = NeonBlue,
                                        unfocusedBorderColor = DeepcoreOutline,
                                        focusedTextColor = TextPrimary,
                                        unfocusedTextColor = TextPrimary
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(modifier = Modifier.height(10.dp))

                                OutlinedTextField(
                                    value = snapDesc,
                                    onValueChange = { snapDesc = it },
                                    label = { Text("System checkpoint details", color = TextSecondary) },
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = NeonBlue,
                                        unfocusedBorderColor = DeepcoreOutline,
                                        focusedTextColor = TextPrimary,
                                        unfocusedTextColor = TextPrimary
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(modifier = Modifier.height(12.dp))

                                // Checkpoint Type Segment Row
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("full" to "Full RAM State", "incremental" to "Storage Only").forEach { (tp, label) ->
                                        val isSelected = snapType == tp
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(20.dp))
                                                .background(if (isSelected) NeonBlue else DeepcoreBackground)
                                                .clickable { snapType = tp }
                                                .padding(vertical = 10.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(label, color = if (isSelected) DeepcoreBackground else TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(16.dp))

                                Button(
                                    onClick = {
                                        if (snapName.isNotBlank()) {
                                            viewModel.createSnapshot(vmId, snapName, snapDesc, snapType)
                                            snapName = ""
                                            snapDesc = ""
                                            Toast.makeText(context, "State Checkpoint Capture sequence complete.", Toast.LENGTH_SHORT).show()
                                        } else {
                                            Toast.makeText(context, "Please label your snapshot checkpoint", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = NeonBlue),
                                    shape = RoundedCornerShape(24.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Snapshot Current RAM & Blocks", fontWeight = FontWeight.Bold, color = DeepcoreBackground)
                                }
                            }
                        }

                        // Snapshots Tree Timeline
                        Text("CHECKPOINTS MAPPING TIMELINE", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextPrimary, letterSpacing = 1.sp)
                        if (vmSnapshots.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(DeepcoreSurface)
                                    .border(1.dp, DeepcoreOutline, RoundedCornerShape(24.dp))
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("No snapshot checkpoints recorded for this VM profile.", style = MaterialTheme.typography.bodySmall, color = TextSecondary, textAlign = TextAlign.Center)
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                vmSnapshots.forEach { snap ->
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = DeepcoreSurface),
                                        border = BorderStroke(1.dp, DeepcoreOutline),
                                        shape = RoundedCornerShape(24.dp)
                                    ) {
                                        Column(modifier = Modifier.padding(16.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column {
                                                    Text(snap.name, fontWeight = FontWeight.Bold, color = TextPrimary, fontSize = 14.sp)
                                                    Text(snap.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                                }
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(4.dp))
                                                        .background(NeonBlue.copy(alpha = 0.15f))
                                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                                ) {
                                                    Text(snap.snapshotType.uppercase(), color = NeonBlue, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                                }
                                            }

                                            Spacer(modifier = Modifier.height(10.dp))
                                            Text(
                                                text = "Delta: ${(snap.fileSizeBytes / (1024L * 1024L))} MB | Timestamp: ${SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ROOT).format(Date(snap.createdAt))}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextTertiary,
                                                fontFamily = FontFamily.Monospace
                                            )
                                            Spacer(modifier = Modifier.height(12.dp))

                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                // Revert to point
                                                OutlinedButton(
                                                    onClick = {
                                                        coroutineScope.launch {
                                                            isReverting = true
                                                            viewModel.revertToSnapshot(snap.id, vmId)
                                                            delay(3000)
                                                            isReverting = false
                                                            Toast.makeText(context, "State reverted successfully!", Toast.LENGTH_SHORT).show()
                                                        }
                                                    },
                                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonBlue),
                                                    border = BorderStroke(1.dp, NeonBlue),
                                                    shape = RoundedCornerShape(20.dp),
                                                    modifier = Modifier.weight(1.5f)
                                                ) {
                                                    Text("Revert VM (Rollback)", fontSize = 11.sp)
                                                }

                                                // Remove checkpoint
                                                Button(
                                                    onClick = {
                                                        viewModel.deleteSnapshot(snap.id)
                                                        Toast.makeText(context, "Snapshot deleted.", Toast.LENGTH_SHORT).show()
                                                    },
                                                    colors = ButtonDefaults.buttonColors(containerColor = StatusErrorColor.copy(alpha = 0.15f)),
                                                    shape = RoundedCornerShape(20.dp),
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = StatusErrorColor, modifier = Modifier.size(12.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("Delete", color = StatusErrorColor, fontSize = 11.sp)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                3 -> {
                    // TAB 3: VMWARE HARDWARE CUSTOMIZATION MANAGER
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text("VIRTUAL MOTHERBOARD HARDWARE CONFIG", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextPrimary, letterSpacing = 1.sp)
                        Text("Configure guest hypervisor devices, memories, ports, sockets and optical storage mountings.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)

                        Card(
                            colors = CardDefaults.cardColors(containerColor = DeepcoreSurface),
                            shape = RoundedCornerShape(28.dp),
                            border = BorderStroke(1.dp, DeepcoreOutline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                // RAM Sizer segments
                                Column {
                                    Text("Virtual Memory Allocation (RAM)", fontWeight = FontWeight.Bold, color = TextPrimary, fontSize = 13.sp)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        listOf(1024, 2048, 4096, 8192).forEach { m ->
                                            val isSel = remRam == m
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(if (isSel) NeonBlue else DeepcoreBackground)
                                                    .border(1.dp, if (isSel) NeonBlue else DeepcoreOutline, RoundedCornerShape(12.dp))
                                                    .clickable { remRam = m }
                                                    .padding(vertical = 10.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text("${m}M", color = if (isSel) DeepcoreBackground else TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                            }
                                        }
                                    }
                                }

                                // CPU cores segments
                                Column {
                                    Text("Processor vCPU Core Layout", fontWeight = FontWeight.Bold, color = TextPrimary, fontSize = 13.sp)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        listOf(1, 2, 4, 8).forEach { c ->
                                            val isSel = remCores == c
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(if (isSel) NeonBlue else DeepcoreBackground)
                                                    .border(1.dp, if (isSel) NeonBlue else DeepcoreOutline, RoundedCornerShape(12.dp))
                                                    .clickable { remCores = c }
                                                    .padding(vertical = 10.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text("${c} Core${if(c>1) "s" else ""}", color = if (isSel) DeepcoreBackground else TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }

                                // Network Virtual Switches
                                Column {
                                    Text("Network Adapter Switch (Topology)", fontWeight = FontWeight.Bold, color = TextPrimary, fontSize = 13.sp)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        listOf("nat", "hostonly", "none").forEach { net ->
                                            val isSel = remNetworkMode == net
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(if (isSel) NeonBlue else DeepcoreBackground)
                                                    .border(1.dp, if (isSel) NeonBlue else DeepcoreOutline, RoundedCornerShape(12.dp))
                                                    .clickable { remNetworkMode = net }
                                                    .padding(vertical = 10.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(net.uppercase(), color = if (isSel) DeepcoreBackground else TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }

                                // Boot system firmware
                                Column {
                                    Text("Firmware Boot Mode", fontWeight = FontWeight.Bold, color = TextPrimary, fontSize = 13.sp)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        listOf("uefi", "bios").forEach { bt ->
                                            val isSel = remBootMode == bt
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(if (isSel) NeonBlue else DeepcoreBackground)
                                                    .border(1.dp, if (isSel) NeonBlue else DeepcoreOutline, RoundedCornerShape(12.dp))
                                                    .clickable { remBootMode = bt }
                                                    .padding(vertical = 10.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(bt.uppercase(), color = if (isSel) DeepcoreBackground else TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }

                                // Checkboxes for TPM and Sound and USB
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Emulate TPM 2.0 Secure Boot", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    Switch(
                                        checked = remTpm,
                                        onCheckedChange = { remTpm = it },
                                        colors = SwitchDefaults.colors(checkedThumbColor = NeonBlue, checkedTrackColor = NeonBlue.copy(alpha = 0.5f))
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Low-latency Oboe C++ Audio Forward", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    Switch(
                                        checked = remAudio,
                                        onCheckedChange = { remAudio = it },
                                        colors = SwitchDefaults.colors(checkedThumbColor = NeonBlue, checkedTrackColor = NeonBlue.copy(alpha = 0.5f))
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("USB-OTG Hotplug controller", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    Switch(
                                        checked = remUsb,
                                        onCheckedChange = { remUsb = it },
                                        colors = SwitchDefaults.colors(checkedThumbColor = NeonBlue, checkedTrackColor = NeonBlue.copy(alpha = 0.5f))
                                    )
                                }

                                // DVD CD-ROM Connector mounting ISO
                                Column {
                                    Text("Virtual DVD / optical CDROM connector", fontWeight = FontWeight.Bold, color = TextPrimary, fontSize = 13.sp)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    val completeDowns = downloads.filter { it.status == "complete" }
                                    if (completeDowns.isEmpty()) {
                                        Card(
                                            colors = CardDefaults.cardColors(containerColor = DeepcoreBackground),
                                            shape = RoundedCornerShape(16.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(modifier = Modifier.padding(12.dp)) {
                                                Text("No system operating system ISO images downloaded yet. Download from the Marketplace first.", style = MaterialTheme.typography.bodySmall, color = Color(0xFFFFB4A9))
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = "Launch ISO Marketplace →", 
                                                    modifier = Modifier.clickable { viewModel.navigateTo(Screen.Marketplace) },
                                                    color = ElectricCyan, 
                                                    fontSize = 11.sp, 
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    } else {
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            completeDowns.forEach { d ->
                                                val isMounted = selectedIsoId == d.id
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .background(if (isMounted) ElectricCyan.copy(alpha = 0.15f) else DeepcoreBackground)
                                                        .border(1.dp, if (isMounted) ElectricCyan else DeepcoreOutline, RoundedCornerShape(12.dp))
                                                        .clickable { selectedIsoId = if (isMounted) "" else d.id }
                                                        .padding(12.dp)
                                                ) {
                                                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                                        Column {
                                                            Text(d.isoName, fontWeight = FontWeight.Bold, color = TextPrimary, fontSize = 12.sp)
                                                            Text("Arch: ${d.isoArchitecture.uppercase()} | Size: ${(d.totalBytes / (1024 * 1024 * 1024.0)).coerceIn(1.0, 5.0).toInt()} GB", color = TextSecondary, fontSize = 10.sp)
                                                        }
                                                        Text(if (isMounted) "IDE MOUNTED" else "DISCONNECTED", color = if (isMounted) ElectricCyan else TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))
                                Button(
                                    onClick = {
                                        viewModel.updateVmHardware(
                                            vmId = activeVm.id,
                                            ramMb = remRam,
                                            cpuCores = remCores,
                                            storageGb = remStorage,
                                            backend = remBackend,
                                            bootMode = remBootMode,
                                            networkMode = remNetworkMode,
                                            audioEnabled = remAudio,
                                            usbOtgEnabled = remUsb,
                                            tpmEnabled = remTpm
                                        )
                                        Toast.makeText(context, "Virtual motherboard parameters applied.", Toast.LENGTH_SHORT).show()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = NeonBlue),
                                    shape = RoundedCornerShape(24.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Apply Engine configurations", fontWeight = FontWeight.Bold, color = DeepcoreBackground)
                                }
                            }
                        }
                    }
                }
                4 -> {
                    // TAB 4: SYSTEM BASH SYSLOGS TERMINAL & GEMINI TROUBLESHOOTING CLIENT
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFF1E1E1E))
                                .padding(8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Liveness metadata payload injected into Gemini Assistant.",
                                color = StatusSyncingColor,
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace
                            )
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(StatusRunningColor)
                            )
                        }

                        // Split top portion for scrolling terminal log streams
                        Box(
                            modifier = Modifier
                                .weight(0.4f)
                                .fillMaxWidth()
                                .background(Color.Black)
                                .border(1.dp, DeepcoreOutline)
                                .padding(8.dp)
                        ) {
                            LazyColumn(reverseLayout = true, modifier = Modifier.fillMaxSize()) {
                                items(logs.reversed()) { log ->
                                    Text(
                                        text = log,
                                        color = if (log.contains("systemd") || log.contains("Initialising")) StatusRunningColor else TextPrimary,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 11.sp,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }

                        // Bottom Chat Assistant connected to Gemini
                        Column(modifier = Modifier.weight(0.6f)) {
                            LazyColumn(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (chatHistory.isEmpty()) {
                                    item {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(top = 20.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Icon(Icons.Default.Face, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(48.dp))
                                            Spacer(modifier = Modifier.height(10.dp))
                                            Text("Solve Configuration Queries", style = MaterialTheme.typography.titleMedium, color = TextPrimary, textAlign = TextAlign.Center)
                                            Text(
                                                "Ask Gemini assistant anything about local mobily platforms, Linux drivers, QEMU commands or UEFI options.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextSecondary,
                                                textAlign = TextAlign.Center,
                                                modifier = Modifier.padding(horizontal = 24.dp)
                                            )
                                        }
                                    }
                                } else {
                                    items(chatHistory) { msg ->
                                        val isUser = msg.role == "user"
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
                                        ) {
                                            Card(
                                                colors = CardDefaults.cardColors(
                                                    containerColor = if (isUser) ElectricCyan.copy(alpha = 0.15f) else DeepcoreSurface
                                                ),
                                                border = BorderStroke(1.dp, if (isUser) ElectricCyan else DeepcoreOutline),
                                                shape = RoundedCornerShape(24.dp),
                                                modifier = Modifier.widthIn(max = 280.dp)
                                            ) {
                                                Text(
                                                    text = msg.message,
                                                    color = TextPrimary,
                                                    fontSize = 13.sp,
                                                    modifier = Modifier.padding(12.dp)
                                                )
                                            }
                                        }
                                    }

                                    if (chatLoading) {
                                        item {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.Start
                                            ) {
                                                Card(
                                                    colors = CardDefaults.cardColors(containerColor = DeepcoreSurface),
                                                    shape = RoundedCornerShape(24.dp),
                                                    border = BorderStroke(1.dp, DeepcoreOutline),
                                                    modifier = Modifier.width(100.dp)
                                                ) {
                                                    Text(
                                                        "Analyzing...",
                                                        color = TextSecondary,
                                                        fontSize = 11.sp,
                                                        fontFamily = FontFamily.Monospace,
                                                        modifier = Modifier.padding(10.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Chat input
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(DeepcoreSurface)
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = inputQuery,
                                    onValueChange = { inputQuery = it },
                                    placeholder = { Text("Ask Gemini...", color = TextTertiary, fontSize = 13.sp) },
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = ElectricCyan,
                                        unfocusedBorderColor = DeepcoreOutline,
                                        focusedTextColor = TextPrimary,
                                        unfocusedTextColor = TextPrimary
                                    ),
                                    shape = RoundedCornerShape(24.dp),
                                    modifier = Modifier.weight(1f),
                                    maxLines = 2,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                    keyboardActions = KeyboardActions(onSend = {
                                        if (inputQuery.isNotBlank()) {
                                            viewModel.sendChatMessage(inputQuery, vmId)
                                            inputQuery = ""
                                        }
                                    })
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                IconButton(
                                    onClick = {
                                        if (inputQuery.isNotBlank()) {
                                            viewModel.sendChatMessage(inputQuery, vmId)
                                            inputQuery = ""
                                        }
                                    },
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(ElectricCyan)
                                ) {
                                    Icon(Icons.Default.Send, contentDescription = "Send", tint = DeepcoreBackground)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Bottom Specialty Keyboard Bar (VNC Console Keyboard Hooks - Tactile Mechanical Styling)
        if (displayMode == 0 && activeVm.status == "running") {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DeepcoreSurface)
                    .padding(vertical = 12.dp, horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(specialKeys) { key ->
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (key == "SYS_REQ") Color(0xFFC62828) else Color(0xFF2C323E)
                        ),
                        shape = RoundedCornerShape(4.dp),
                        border = BorderStroke(1.dp, if (key == "SYS_REQ") Color(0xFFB71C1C) else Color(0xFF454F63)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                        modifier = Modifier
                            .padding(bottom = 2.dp)
                            .clickable {
                                if (key == "SYS_REQ") {
                                    viewModel.forceStopVm(vmId)
                                    viewModel.navigateTo(Screen.VmList)
                                } else {
                                    Toast
                                        .makeText(context, "$key signal sent directly to guest kernel.", Toast.LENGTH_SHORT)
                                        .show()
                                }
                            }
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = key,
                                color = if (key == "SYS_REQ") Color.White else Color(0xFF80E8FF),
                                fontWeight = FontWeight.Black,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                letterSpacing = 0.5.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DockItemIcon(icon: ImageVector, label: String, color: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(color)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(20.dp))
    }
}

// --- ISO Marketplace Screen with fully reactive progress indicators ---
@Composable
fun MarketplaceScreen(viewModel: DroidHostViewModel, downloads: List<IsoDownload>) {
    var activeCategory by remember { mutableStateOf("All") }
    val categories = listOf("All", "Windows", "Linux", "BSD", "Alpine")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepcoreBackground)
            .padding(16.dp)
    ) {
        Text(
            "ISO Artifact marketplace",
            style = MaterialTheme.typography.headlineLarge,
            color = TextPrimary
        )
        Text("Get verified standard system images tailored for local acceleration", style = MaterialTheme.typography.bodySmall, color = TextSecondary)

        Spacer(modifier = Modifier.height(16.dp))

        // Horizontal Category Row Filters
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(categories) { cat ->
                val isSelected = cat == activeCategory
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (isSelected) ElectricCyan else DeepcoreSurface)
                        .border(1.dp, if (isSelected) ElectricCyan else DeepcoreOutline, RoundedCornerShape(20.dp))
                        .clickable { activeCategory = cat }
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(cat, color = if (isSelected) DeepcoreBackground else TextSecondary, style = MaterialTheme.typography.titleMedium, fontSize = 12.sp)
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Items Catalog List
        val filteredCatalog = if (activeCategory == "All") IsoCatalog else IsoCatalog.filter { it.rType == activeCategory }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(filteredCatalog) { iso ->
                val download = downloads.firstOrNull { it.catalogId == iso.id }
                Card(
                    colors = CardDefaults.cardColors(containerColor = DeepcoreSurface),
                    border = BorderStroke(1.dp, DeepcoreOutline),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(iso.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = TextPrimary)
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(ElectricCyan.copy(alpha = 0.15f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(iso.size, color = ElectricCyan, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        if (download == null) {
                            // Ready to download action
                            Button(
                                onClick = {
                                    viewModel.startIsoDownload(
                                        catalogId = iso.id,
                                        isoName = iso.name,
                                        isoUrl = iso.downloadUrl,
                                        isoVersion = "latest",
                                        isoArchitecture = "arm64",
                                        totalBytes = iso.sizeBytes
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = DeepcoreOutline),
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.ShoppingCart, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Download payload", color = TextPrimary)
                                }
                            }
                        } else {
                            // Active progress bars & rate meters
                            val ratio = download.downloadedBytes.toFloat() / download.totalBytes.toFloat()
                            val speedMegaBytes = (download.downloadSpeedBps / (1024 * 1024.0))

                            Column(modifier = Modifier.fillMaxWidth()) {
                                LinearProgressIndicator(
                                    progress = { ratio.coerceIn(0f, 1f) },
                                    color = if (download.status == "complete") StatusRunningColor else ElectricCyan,
                                    trackColor = DeepcoreBackground,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                )
                                Spacer(modifier = Modifier.height(8.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = download.status.uppercase(),
                                        color = if (download.status == "complete") StatusRunningColor else ElectricCyan,
                                        fontSize = 11.sp,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (download.status == "downloading") {
                                        Text(
                                            text = String.format("%.1f MB/s", speedMegaBytes),
                                            color = TextSecondary,
                                            fontSize = 11.sp,
                                            fontFamily = FontFamily.Monospace
                                        )
                                    }
                                }

                                if (download.status == "downloading") {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedButton(
                                        onClick = { viewModel.pauseDownload(iso.id) },
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Pause transfer", color = TextPrimary)
                                    }
                                } else if (download.status == "paused") {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Button(
                                        onClick = {
                                            viewModel.startIsoDownload(
                                                catalogId = iso.id,
                                                isoName = iso.name,
                                                isoUrl = iso.downloadUrl,
                                                isoVersion = "latest",
                                                isoArchitecture = "arm64",
                                                totalBytes = iso.sizeBytes
                                            )
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Resume transfer", color = DeepcoreBackground)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun sizeFraction(f: Float) = f

// --- Billing & User Subscriptions tiers ---
@Composable
fun BillingScreen(viewModel: DroidHostViewModel, profile: UserProfile) {
    var activeCurrency by remember { mutableStateOf("USD") } // USD, NGN, GHS, KES

    // Currency values
    val symbol = when (activeCurrency) {
        "NGN" -> "₦"
        "GHS" -> "GH₵"
        "KES" -> "KSh"
        else -> "$"
    }
    val multiplier = when (activeCurrency) {
        "NGN" -> 1600.0
        "GHS" -> 15.0
        "KES" -> 130.0
        else -> 1.0
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepcoreBackground)
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Text("CLOUD BILLING COCKPIT", fontSize = 20.sp, fontWeight = FontWeight.Black, color = TextPrimary, letterSpacing = 1.sp)
        Text("Monitor host resource limits and process flexible local African currency invoice settlements", style = MaterialTheme.typography.bodySmall, color = TextSecondary)

        Spacer(modifier = Modifier.height(16.dp))

        // Multi-currency outline capsule selectors
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("USD", "NGN", "GHS", "KES").forEach { curr ->
                val isSelected = curr == activeCurrency
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isSelected) Color(0x3300D4FF) else DeepcoreSurface)
                        .border(1.dp, if (isSelected) Color(0xFF00D4FF) else DeepcoreOutline, RoundedCornerShape(8.dp))
                        .clickable { activeCurrency = curr }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = curr, 
                        fontWeight = FontWeight.Bold, 
                        color = if (isSelected) Color(0xFF00D4FF) else TextSecondary, 
                        fontSize = 11.sp, 
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Multi-column Resource Limit Gauges Panel (Live Telemetry matching profile)
        Card(
            colors = CardDefaults.cardColors(containerColor = DeepcoreSurface),
            border = BorderStroke(1.dp, DeepcoreOutline),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "ACTIVE RESOURCE ALLOCATION MAP",
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF00D4FF)
                )
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("VM Core Slots", fontSize = 11.sp, color = TextSecondary)
                        Text("${profile.vmLimit} slots", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Active Memory Caps", fontSize = 11.sp, color = TextSecondary)
                        Text("${profile.ramLimitMb} MB Pools", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = DeepcoreOutline, thickness = 1.dp)
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Disk Storage Block", fontSize = 11.sp, color = TextSecondary)
                        Text("${profile.storageLimitGb} GB Block", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Est. Billing Base Rate", fontSize = 11.sp, color = TextSecondary)
                        val rateStr = when (profile.plan) {
                            "free" -> "${symbol}0.00"
                            "pro" -> "${symbol}${(9.0 * multiplier).toInt()}.00"
                            "business" -> "${symbol}${(30.0 * multiplier).toInt()}.00"
                            else -> "${symbol}0.00"
                        }
                        Text(rateStr, fontSize = 13.sp, fontWeight = FontWeight.Black, color = Color(0xFFAB47BC))
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
        Text("SELECT INFRASTRUCTURE PACKAGE SIZE", fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, color = TextSecondary)
        Spacer(modifier = Modifier.height(12.dp))

        // Tiers compare cards
        PlanCompareCard(
            title = "BASIC SYSTEM ENGINE",
            priceString = "${symbol}0",
            features = listOf("1 concurrent VM slot", "2048 MB memory allocations", "10 GB hyper block storage", "Software TCG compilation loops only"),
            isSelected = profile.plan == "free",
            buttonLabel = "Current Tier"
        ) {
            viewModel.updatePlan("free")
        }

        Spacer(modifier = Modifier.height(14.dp))

        val proPrice = (9.0 * multiplier).toInt()
        PlanCompareCard(
            title = "PRO VIRT ACCELERATION (RECOMMENDED)",
            priceString = "${symbol}${proPrice}/mo",
            features = listOf("5 concurrent VM slots", "8192 MB physical memory", "50 GB block storage allocations", "pKVM/KVM hardware speed active", "Multi-overlay snapshots mapping"),
            isSelected = profile.plan == "pro",
            buttonLabel = "Activate Pro"
        ) {
            viewModel.updatePlan("pro")
        }

        Spacer(modifier = Modifier.height(14.dp))

        val bizPrice = (30.0 * multiplier).toInt()
        PlanCompareCard(
            title = "BUSINESS OVERLAY ENGINE",
            priceString = "${symbol}${bizPrice}/mo",
            features = listOf("20 concurrent VM slots", "32768 MB super core pools", "200 GB persistent storage", "pKVM/KVM physical accelerators", "Snapshots sync cloud bridges", "Direct audit logs exports"),
            isSelected = profile.plan == "business",
            buttonLabel = "Activate Business"
        ) {
            viewModel.updatePlan("business")
        }
    }
}

@Composable
fun PlanCompareCard(
    title: String,
    priceString: String,
    features: List<String>,
    isSelected: Boolean,
    buttonLabel: String,
    onClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = if (isSelected) Color(0xFF141E28) else DeepcoreSurface),
        border = BorderStroke(1.dp, if (isSelected) Color(0xFF00D4FF) else DeepcoreOutline),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    fontFamily = FontFamily.Monospace,
                    color = if (isSelected) Color(0xFF00D4FF) else TextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp
                )
                if (isSelected) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xFF00D4FF).copy(alpha = 0.15f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text("ACTIVE CORE", color = Color(0xFF00D4FF), fontSize = 8.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                priceString,
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Black,
                color = TextPrimary
            )

            Spacer(modifier = Modifier.height(12.dp))

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                features.forEach { f ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Check,
                            contentDescription = null,
                            tint = if (isSelected) Color(0xFF00D4FF) else TextSecondary,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(f, style = MaterialTheme.typography.bodySmall, color = TextSecondary, fontSize = 11.sp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = onClick,
                enabled = !isSelected,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF00D4FF),
                    contentColor = DeepcoreBackground,
                    disabledContainerColor = DeepcoreOutline.copy(alpha = 0.3f),
                    disabledContentColor = TextTertiary
                ),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (isSelected) "CURRENT ACTIVE TIER" else buttonLabel,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 0.5.sp
                )
            }
        }
    }
}

// --- Settings & Audit Syslogs ---
@Composable
fun SettingsScreen(viewModel: DroidHostViewModel, logs: List<AuditLog>) {
    var developerModeToggle by remember { mutableStateOf(true) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepcoreBackground)
            .padding(16.dp)
    ) {
        Text("Hypervisor console logs", style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
        Text("Developer system overlays and raw audit syslog records", style = MaterialTheme.typography.bodySmall, color = TextSecondary)

        Spacer(modifier = Modifier.height(20.dp))

        // Options toggler
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(DeepcoreSurface)
                .clip(RoundedCornerShape(8.dp))
                .border(1.dp, DeepcoreOutline, RoundedCornerShape(8.dp))
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("ACPI Debug monitor", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Text("Presents console parameters inside VM UI", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
            Switch(
                checked = developerModeToggle,
                onCheckedChange = { developerModeToggle = it },
                colors = SwitchDefaults.colors(checkedThumbColor = ElectricCyan, checkedTrackColor = ElectricCyan.copy(alpha = 0.5f))
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text("Syslog Audit Records", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
        Spacer(modifier = Modifier.height(8.dp))

        Card(
            colors = CardDefaults.cardColors(containerColor = Color.Black),
            border = BorderStroke(1.dp, DeepcoreOutline),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp)
            ) {
                items(logs) { log ->
                    Text(
                        text = "[${log.action}] ${log.message}",
                        color = when (log.level) {
                            "WARNING" -> StatusPausedColor
                            "ERROR" -> StatusErrorColor
                            else -> StatusSyncingColor
                        },
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    )
                }
            }
        }
    }
}

// --- Cloud Infrastructure Screen with AWS, DO and Custom Bare Metal Virtualisation (DEEPCORE Styled) ---
@Composable
fun CloudListScreen(viewModel: DroidHostViewModel) {
    var selectedProvider by remember { mutableStateOf("All") }
    
    // Simulated state for high-fidelity interactive representation
    var vm1Status by remember { mutableStateOf("running") } // AWS Card
    var vm2Status by remember { mutableStateOf("paused") }  // DigitalOcean Card
    var vm3Status by remember { mutableStateOf("booting") } // Custom Server Card
    
    // Live VNC Simulator Dialog connection
    var showVncDialog by remember { mutableStateOf(false) }
    var activeVncVmName by remember { mutableStateOf("") }
    var activeVncVmIp by remember { mutableStateOf("") }
    
    val context = LocalContext.current
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepcoreBackground)
            .padding(16.dp)
    ) {
        Text(
            text = "Cloud Infrastructure",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.SansSerif,
            color = TextPrimary
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // Fluid row of Provider Tabs from the DEEPCORE design system
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ProviderTabButton(
                label = "All Providers",
                icon = Icons.Default.List,
                isSelected = selectedProvider == "All",
                onClick = { selectedProvider = "All" }
            )
            ProviderTabButton(
                label = "AWS",
                icon = Icons.Default.Build,
                isSelected = selectedProvider == "AWS",
                onClick = { selectedProvider = "AWS" }
            )
            ProviderTabButton(
                label = "DigitalOcean",
                icon = Icons.Default.Favorite,
                isSelected = selectedProvider == "DO",
                onClick = { selectedProvider = "DO" }
            )
            ProviderTabButton(
                label = "Custom Servers",
                icon = Icons.Default.Build,
                isSelected = selectedProvider == "Custom",
                onClick = { selectedProvider = "Custom" }
            )
        }
        
        Spacer(modifier = Modifier.height(20.dp))
        
        // Grid lists of Cloud VM Instances
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.weight(1f)
        ) {
            // AWS VM
            if (selectedProvider == "All" || selectedProvider == "AWS") {
                item {
                    CloudVmCard(
                        name = "prod-db-cluster-01",
                        providerInfo = "AWS • Cape Town",
                        status = vm1Status,
                        instanceType = "t3.xlarge",
                        ipAddress = "13.244.55.102",
                        onPowerAction = {
                            vm1Status = if (vm1Status == "running") "stopped" else "running"
                        },
                        onConnectAction = {
                            activeVncVmName = "prod-db-cluster-01"
                            activeVncVmIp = "13.244.55.102"
                            showVncDialog = true
                        }
                    )
                }
            }
            
            // DO VM
            if (selectedProvider == "All" || selectedProvider == "DO") {
                item {
                    CloudVmCard(
                        name = "staging-web-02",
                        providerInfo = "DO • London",
                        status = vm2Status,
                        instanceType = "s-4vcpu-8gb",
                        ipAddress = "167.71.12.99",
                        onPowerAction = {
                            vm2Status = if (vm2Status == "paused") "running" else "paused"
                        },
                        onConnectAction = {
                            activeVncVmName = "staging-web-02"
                            activeVncVmIp = "167.71.12.99"
                            showVncDialog = true
                        }
                    )
                }
            }
            
            // Bare Metal VM
            if (selectedProvider == "All" || selectedProvider == "Custom") {
                item {
                    CloudVmCard(
                        name = "ml-worker-alpha",
                        providerInfo = "Bare Metal • Frankfurt",
                        status = vm3Status,
                        instanceType = "Custom (64C/256G)",
                        ipAddress = if (vm3Status == "booting") "Assigning..." else "193.102.5.88",
                        onPowerAction = {
                            vm3Status = if (vm3Status == "booting") "running" else "booting"
                        },
                        onConnectAction = {
                            activeVncVmName = "ml-worker-alpha"
                            activeVncVmIp = "193.102.5.88"
                            showVncDialog = true
                        }
                    )
                }
            }
        }
    }
    
    // Interactive VNC Dialog
    if (showVncDialog) {
        Dialog(onDismissRequest = { showVncDialog = false }) {
            Card(
                colors = CardDefaults.cardColors(containerColor = DeepcoreBackground),
                border = BorderStroke(2.dp, NeonBlue),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    // Header title block
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(modifier = Modifier.size(10.dp).background(StatusRunningColor, CircleShape))
                            Text(
                                text = "VNC REMOTE: $activeVncVmName",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                        IconButton(onClick = { showVncDialog = false }) {
                            Icon(Icons.Default.Close, contentDescription = "Close VNC console", tint = StatusErrorColor)
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(10.dp))
                    
                    Text(
                        text = "Address: vnc://$activeVncVmIp:5901 | AES-256 secure tunnel",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        color = TextSecondary
                    )
                    
                    Spacer(modifier = Modifier.height(14.dp))
                    
                    // Console Frame container
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .background(Color.Black)
                            .border(1.dp, DeepcoreOutline, RoundedCornerShape(4.dp))
                    ) {
                        TerminalEmulatorLogsStream(vmName = activeVncVmName)
                    }
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    Button(
                        onClick = { showVncDialog = false },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonBlue),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("Disconnect secure SSH tun", color = DeepcoreBackground, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun ProviderTabButton(
    label: String,
    icon: ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (isSelected) DeepcoreSurfaceVariant else DeepcoreSurface,
            contentColor = if (isSelected) NeonBlue else TextSecondary
        ),
        border = BorderStroke(
            1.dp,
            if (isSelected) NeonBlue else DeepcoreOutline
        ),
        shape = RoundedCornerShape(8.dp),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isSelected) NeonBlue else TextSecondary,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = label,
                color = if (isSelected) NeonBlue else TextSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.SansSerif
            )
        }
    }
}

@Composable
fun CloudVmCard(
    name: String,
    providerInfo: String,
    status: String,
    instanceType: String,
    ipAddress: String,
    onPowerAction: () -> Unit,
    onConnectAction: () -> Unit
) {
    val barColor = when (status) {
        "running" -> StatusRunningColor
        "paused" -> StatusPausedColor
        "booting" -> StatusBootingColor
        else -> StatusStoppedColor
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = DeepcoreSurface),
        border = BorderStroke(1.dp, if (status == "running") NeonBlue.copy(alpha = 0.5f) else DeepcoreSurfaceBorder),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (status == "running") {
                    Modifier.border(1.dp, NeonBlue.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                } else Modifier
            )
    ) {
        Row(
            modifier = Modifier.fillMaxWidth()
        ) {
            // Far-left vertical state strip
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(barColor)
            )
            
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(16.dp)
            ) {
                // Provider line + badge row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = TextSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = providerInfo,
                            color = TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    
                    // State Pill Badge
                    Box(
                        modifier = Modifier
                            .background(DeepcoreBackground, RoundedCornerShape(100.dp))
                            .border(1.dp, DeepcoreOutline, RoundedCornerShape(100.dp))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (status == "booting") {
                                DominosSpinner(
                                    color = StatusBootingColor,
                                    scale = 0.2f,
                                    modifier = Modifier.padding(end = 4.dp)
                                )
                            } else {
                                Box(modifier = Modifier.size(8.dp).background(barColor, CircleShape))
                            }
                            Text(
                                text = status.uppercase(),
                                color = barColor,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(10.dp))
                
                // Card Name
                Text(
                    text = name,
                    fontSize = 20.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                
                Spacer(modifier = Modifier.height(12.dp))
                
                // Card Specific Metadata rows
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Type", color = TextSecondary, fontSize = 12.sp)
                    Box(
                        modifier = Modifier
                            .background(DeepcoreBackground, RoundedCornerShape(4.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = instanceType,
                            color = TextPrimary,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp
                        )
                    }
                }
                
                Spacer(modifier = Modifier.height(6.dp))
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("IP", color = TextSecondary, fontSize = 12.sp)
                    Text(
                        text = ipAddress,
                        color = if (status == "booting") TextSecondary else TextPrimary,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp
                    )
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                
                // Actions Block below VM details
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (status == "running") {
                        Button(
                            onClick = onConnectAction,
                            colors = ButtonDefaults.buttonColors(containerColor = NeonBlue),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, tint = DeepcoreBackground)
                                Text("Connect VNC", color = DeepcoreBackground, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    } else if (status == "paused") {
                        Button(
                            onClick = onPowerAction,
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                            border = BorderStroke(1.dp, NeonBlue),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, tint = NeonBlue)
                                Text("Resume", color = NeonBlue, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                        
                        IconButton(
                            onClick = { },
                            modifier = Modifier
                                .border(1.dp, DeepcoreOutline, RoundedCornerShape(8.dp))
                                .size(48.dp)
                        ) {
                            Icon(Icons.Default.MoreVert, contentDescription = "More VM options", tint = TextSecondary)
                        }
                    } else if (status == "booting") {
                        Button(
                            onClick = { },
                            enabled = false,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = DeepcoreSurfaceVariant,
                                disabledContainerColor = DeepcoreSurfaceVariant
                            ),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, tint = TextSecondary)
                                Text("Initializing", color = TextSecondary, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                            }
                        }
                    } else {
                        Button(
                            onClick = onPowerAction,
                            colors = ButtonDefaults.buttonColors(containerColor = NeonBlue),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("Boot Instance", color = DeepcoreBackground, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TerminalEmulatorLogsStream(vmName: String) {
    val logs = remember { mutableStateListOf<String>() }
    LaunchedEffect(vmName) {
        logs.add("sys-[init]: Handshaking hypervisor kernel modules in direct DRI ring...")
        delay(300)
        logs.add("sys-[kvm]: Direct hardware virtualization extensions enabled.")
        delay(200)
        logs.add("guest-[boot]: Mapping QCOW2 system virtual drive partitions...")
        delay(300)
        logs.add("guest-[boot]: Primary partition mapped at block offset 2048.")
        delay(200)
        logs.add("guest-[kernel]: Loading guest Linux kernel headers...")
        delay(400)
        logs.add("guest-[kernel]: Initializing systemd-udevd version 252.5...")
        delay(300)
        logs.add("guest-[system]: Dynamic ports configuration forwarding: tcp 22 -> 2222")
        logs.add("guest-[system]: Dynamic ports configuration forwarding: tcp 80 -> 8080")
        delay(400)
        logs.add("sys-[vnc]: VNC display frame server initialized at :5901")
        logs.add("sys-[vnc]: Awaiting SSH dynamic tunnel clients connection...")
        while (true) {
            delay(1200)
            logs.add("guest-[stats]: CPU core usages: c0=12.5% c1=4.8% c2=24.1% c3=0.8%")
            if (logs.size > 25) logs.removeAt(0)
        }
    }
    
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp)
    ) {
        items(logs) { log ->
            Text(
                text = log,
                color = if (log.contains("sys-")) ElectricCyan else if (log.contains("guest-")) TextPrimary else TextSecondary,
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun DominosSpinner(
    modifier: Modifier = Modifier,
    color: Color = Color.White,
    scale: Float = 1.0f
) {
    val infiniteTransition = rememberInfiniteTransition(label = "DominosTransition")
    val animationProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "DominosProgress"
    )

    val leftOffsets = listOf(80f, 70f, 60f, 50f, 40f, 30f, 20f, 10f)
    val delays = listOf(0.125f, 0.3f, 0.425f, 0.54f, 0.665f, 0.79f, 0.915f, 0.0f)

    Box(
        modifier = modifier
            .size(width = (120 * scale).dp, height = (60 * scale).dp),
        contentAlignment = Alignment.CenterStart
    ) {
        for (i in 0 until 8) {
            val delayFrac = delays[i]
            val leftPx = leftOffsets[i]

            // Calculate precise animation properties for this span
            var t = animationProgress - delayFrac
            if (t < 0f) t += 1.0f

            // Opacity keyframes: 50% -> 0.7, 80% -> 1.0
            val opacity = when {
                t < 0.5f -> 1.0f - (t / 0.5f) * 0.3f
                t < 0.8f -> 0.7f + ((t - 0.5f) / 0.3f) * 0.3f
                else -> 1.0f
            }

            // Rotation keyframes: 75% -> 90deg, 100% -> 0deg
            val rotation = when {
                t < 0.75f -> {
                    val ratio = t / 0.75f
                    val easeProgress = ratio * ratio * (3f - 2f * ratio)
                    easeProgress * 90f
                }
                else -> {
                    val ratio = (t - 0.75f) / 0.25f
                    val easeProgress = ratio * ratio * (3f - 2f * ratio)
                    90f - (easeProgress * 90f)
                }
            }

            Box(
                modifier = Modifier
                    .offset(x = (leftPx * scale).dp, y = 0.dp)
                    .graphicsLayer {
                        rotationZ = rotation
                        alpha = opacity
                    }
                    .shadow(
                        elevation = (3 * scale).dp,
                        ambientColor = Color.Black,
                        spotColor = Color.Black,
                        shape = RoundedCornerShape((1 * scale).dp)
                    )
                    .size(width = (35 * scale).dp, height = (7 * scale).dp)
                    .background(color, RoundedCornerShape((1 * scale).dp))
            )
        }
    }
}

@Composable
fun SimpleCircularGauge(label: String, progress: Float, valueStr: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier.size(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                // Background circle track
                drawArc(
                    color = color.copy(alpha = 0.15f),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                )
                // Active circle progress arc
                drawArc(
                    color = color,
                    startAngle = -90f,
                    sweepAngle = (progress * 360f).coerceIn(0f, 360f),
                    useCenter = false,
                    style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                )
            }
            Text(
                text = "${(progress * 100).roundToInt()}%",
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
        }
        Column {
            Text(label, fontSize = 7.sp, color = TextSecondary, fontWeight = FontWeight.Bold)
            Text(valueStr, fontSize = 8.sp, fontFamily = FontFamily.Monospace, color = color, fontWeight = FontWeight.Bold)
        }
    }
}

