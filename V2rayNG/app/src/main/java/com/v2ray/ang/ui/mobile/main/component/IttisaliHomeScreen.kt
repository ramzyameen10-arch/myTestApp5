package com.v2ray.ang.ui.mobile.main.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.v2ray.ang.R
import com.v2ray.ang.dto.ConnectionTestResult
import com.v2ray.ang.ui.mobile.main.MainAction
import com.v2ray.ang.ui.mobile.main.MainStatus
import com.v2ray.ang.vm.MainViewModel
import kotlinx.coroutines.delay

private val DarkBg = Color(0xFF0E1116)
private val TextPrimary = Color(0xFFFFFFFF)
private val TextSecondary = Color(0xFFB0BEC5)
private val TextHint = Color(0xFF78909C)
private val BoxBorder = Color(0xFF90A4AE)
private val AutoButton = Color(0xFF1E88E5)
private val PanelBg = Color(0xFF161B22)
private val GreenDot = Color(0xFF43A047)
private val GreyDot = Color(0xFF455A64)
private val RedDot = Color(0xFFE53935)

/**
 * واجهة "اتصالي" الرئيسية. واجهة عرض تعتمد على الـ ViewModel نفسه،
 * فكل تفاعل فيها ينفّذ الإجراء نفسه في الواجهة الأصلية.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun IttisaliHomeScreen(
    mainViewModel: MainViewModel,
    onAction: (MainAction) -> Unit,
    onOpenClassic: () -> Unit,
) {
    val uiState by mainViewModel.uiState.collectAsStateWithLifecycle()
    val groupId = mainViewModel.defaultSubscriptionId().ifEmpty { uiState.selectedGroupId }
    val serversFlow = remember(groupId) {
        mainViewModel.serversForGroup(groupId)
    }
    val servers by serversFlow.collectAsStateWithLifecycle()
    val selected = servers.firstOrNull { it.guid == uiState.selectedGuid }
    val autoSwitch by mainViewModel.autoSwitchEnabled.collectAsStateWithLifecycle()
    val notice by mainViewModel.autoSwitchNotice.collectAsStateWithLifecycle()
    val wifiMode by mainViewModel.wifiMode.collectAsStateWithLifecycle()
    val cellMode by mainViewModel.cellMode.collectAsStateWithLifecycle()
    val networkType by mainViewModel.activeNetworkType.collectAsStateWithLifecycle()
    val underlyingType by mainViewModel.underlyingNetworkType.collectAsStateWithLifecycle()
    val carriedType = if (uiState.isRunning) underlyingType else 0
    val wifiName by mainViewModel.wifiModeName.collectAsStateWithLifecycle()
    val cellName by mainViewModel.cellModeName.collectAsStateWithLifecycle()

    // بعد التحديث قد تتغير معرّفات التكوينات، فنربط الاختيار بالتكوين الذي يحمل الاسم نفسه
    LaunchedEffect(servers, wifiMode, cellMode) {
        if (servers.isEmpty()) return@LaunchedEffect
        fun relink(transport: Int, mode: String, name: String) {
            if (mode == "auto" || mode.isEmpty() || servers.any { it.guid == mode }) return
            val match = servers.firstOrNull { it.profile.remarks == name } ?: return
            mainViewModel.setNetworkMode(transport, match.guid, match.profile.remarks)
        }
        relink(1, wifiMode, wifiName)
        relink(2, cellMode, cellName)
    }
    val modeOptions = servers.map { it.guid to it.profile.remarks }

    var menuOpen by remember { mutableStateOf(false) }
    var refreshing by remember { mutableStateOf(false) }
    var refreshMessage by remember { mutableStateOf("") }
    var showAutoTip by remember { mutableStateOf(false) }

    val running = uiState.isRunning
    val testing = uiState.isTesting
    val accent = if (running) Color(0xFF43A047) else Color(0xFF78909C)
    val canToggle = running || selected != null

    // نتيجة القياس تأتي في الحالة نفسها التي تعرضها الواجهة الأصلية، وتبقى حتى الانفصال.
    var lastTest by remember { mutableStateOf<ConnectionTestResult?>(null) }
    val currentStatus = uiState.status
    LaunchedEffect(currentStatus) {
        if (currentStatus is MainStatus.ConnectionTest) lastTest = currentStatus.result
    }
    LaunchedEffect(running) {
        if (!running) lastTest = null
    }

    // نتيجة الاختبار تظهر داخل زر "اختبار الاتصال" لمدة دقيقة ثم يعود الزر لحالته.
    var resultUntil by remember { mutableStateOf(0L) }
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(lastTest) {
        if (lastTest != null) resultUntil = System.currentTimeMillis() + 60_000
    }
    LaunchedEffect(resultUntil) {
        while (System.currentTimeMillis() < resultUntil) {
            now = System.currentTimeMillis()
            delay(1_000)
        }
        now = System.currentTimeMillis()
    }
    val resultActive = now < resultUntil && lastTest != null

    // الرسالة العامة الواحدة أعلى الشاشة، وتختفي بعد مدة قصيرة.
    val banner = if (refreshMessage.isNotEmpty()) refreshMessage else notice.orEmpty()
    LaunchedEffect(banner) {
        if (banner.isNotEmpty()) {
            delay(4_000)
            if (!refreshing) refreshMessage = ""
            mainViewModel.clearNotice()
        }
    }
    LaunchedEffect(showAutoTip) {
        if (showAutoTip) {
            delay(2_000)
            showAutoTip = false
        }
    }

    // بعد ظهور حالة "متصل" يُجرى اختبار الاتصال تلقائياً.
    LaunchedEffect(running) {
        if (running) onAction(MainAction.TestCurrentServer)
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(DarkBg)
                .padding(start = 20.dp, end = 20.dp, top = 40.dp, bottom = 48.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (banner.isNotEmpty()) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(PanelBg)
                        .padding(12.dp)
                ) {
                    Text(text = banner, fontSize = 16.sp, color = TextSecondary)
                }
                Spacer(Modifier.height(10.dp))
            }

            // حاوية واحدة: اختر تكوين، أيقونات التحديث والاختيار التلقائي والإعدادات، وأوضاع الشبكة
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(PanelBg)
                    .padding(16.dp)
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "اختر تكوين:",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onOpenClassic, modifier = Modifier.size(44.dp)) {
                        Icon(
                            painter = painterResource(R.drawable.ic_settings_24dp),
                            contentDescription = "الواجهة الرئيسية",
                            tint = TextPrimary,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .combinedClickable(
                                onClick = { mainViewModel.autoSelectFirstSuccess() },
                                onLongClick = { showAutoTip = true }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("⚡", fontSize = 22.sp, color = if (servers.isNotEmpty()) AutoButton else TextHint)
                    }
                    IconButton(
                        onClick = {
                            if (!refreshing) {
                                refreshing = true
                                refreshMessage = "جاري تحديث التكوينات..."
                                mainViewModel.refreshDefaultSubscription { msg ->
                                    refreshing = false
                                    refreshMessage = msg
                                }
                            }
                        },
                        modifier = Modifier.size(44.dp)
                    ) {
                        Text("↻", fontSize = 26.sp, color = TextPrimary)
                    }
                }
                if (showAutoTip) {
                    Text(text = "اختيار تلقائي للتكوين", fontSize = 14.sp, color = AutoButton)
                }

                Spacer(Modifier.height(8.dp))

                Box(Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { menuOpen = true },
                        modifier = Modifier.fillMaxWidth().height(60.dp),
                        enabled = servers.isNotEmpty(),
                        border = BorderStroke(2.dp, BoxBorder),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(
                            text = selected?.profile?.remarks
                                ?: if (servers.isEmpty()) "لا توجد تكوينات" else "اختر تكويناً",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextPrimary
                        )
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        servers.forEach { item ->
                            DropdownMenuItem(
                                text = {
                                    val state = when {
                                        item.testDelayMillis > 0L -> "${item.testDelayMillis} ms"
                                        item.testDelayMillis < 0L -> "فشل"
                                        else -> "لم يُختبر"
                                    }
                                    Text("${item.profile.remarks}  —  $state", fontSize = 18.sp)
                                },
                                onClick = {
                                    menuOpen = false
                                    onAction(MainAction.SelectServer(item.guid))
                                    // تغيير التكوين أثناء الاتصال يعيد تشغيل الخدمة بالتكوين الجديد
                                    if (running) mainViewModel.restartSafely()
                                }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                // التبديل التلقائي: معطّل قبل الاتصال، ويعمل بعده
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "تبديل تلقائي للتكوين",
                            fontSize = 17.sp,
                            color = if (running) TextPrimary else TextHint
                        )
                        if (!running) {
                            Text(text = "يعمل بعد الاتصال", fontSize = 14.sp, color = TextHint)
                        }
                    }
                    Switch(
                        checked = autoSwitch,
                        onCheckedChange = { mainViewModel.setAutoSwitchEnabled(it) },
                        enabled = running
                    )
                }

                Spacer(Modifier.height(12.dp))

                NetworkModeRow(
                    label = "شبكة الواي فاي",
                    value = wifiMode,
                    options = modeOptions,
                    connected = networkType == 1,
                    carrying = running && carriedType == 1
                ) { guid -> mainViewModel.setNetworkMode(1, guid, modeOptions.firstOrNull { it.first == guid }?.second ?: "") }
                Spacer(Modifier.height(8.dp))
                NetworkModeRow(
                    label = "البيانات",
                    value = cellMode,
                    options = modeOptions,
                    connected = networkType == 2,
                    carrying = running && carriedType == 2
                ) { guid -> mainViewModel.setNetworkMode(2, guid, modeOptions.firstOrNull { it.first == guid }?.second ?: "") }
            }

            Spacer(Modifier.weight(1f))

            // اختبار الاتصال على اليمين، وزر الاتصال على اليسار، مرفوعان عن الحافة السفلية
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val testLabel = when {
                    testing -> "جاري الاختبار..."
                    resultActive && (lastTest?.delayMillis ?: 0L) > 0L -> "البنج: ${lastTest?.delayMillis} ms"
                    resultActive && lastTest?.errorMessage?.isNotEmpty() == true -> "فشل الاختبار"
                    else -> "اختبار الاتصال"
                }
                OutlinedButton(
                    onClick = { onAction(MainAction.TestCurrentServer) },
                    enabled = running && !testing,
                    border = BorderStroke(1.dp, BoxBorder),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(testLabel, fontSize = 16.sp, color = TextPrimary)
                }

                Box(
                    modifier = Modifier
                        .size(100.dp)
                        .clip(CircleShape)
                        .background(accent)
                        .clickable(enabled = canToggle) { onAction(MainAction.ToggleService) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(if (running) R.drawable.ic_stop_24dp else R.drawable.ic_play_24dp),
                        contentDescription = if (running) "قطع الاتصال" else "اتصال",
                        tint = Color.White,
                        modifier = Modifier.size(46.dp)
                    )
                }
            }
        }
    }
}

/** صف اختيار وضع نوع الشبكة: نقطة خضراء = الشبكة نشطة، ونقطة حمراء = الإنترنت يمر عبرها. */
@Composable
private fun NetworkModeRow(
    label: String,
    value: String,
    options: List<Pair<String, String>>,
    connected: Boolean,
    carrying: Boolean,
    onPick: (String) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    val shown = if (value == "auto") "تلقائي" else options.firstOrNull { it.first == value }?.second ?: "تلقائي"
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(if (connected) GreenDot else GreyDot)
        )
        Spacer(Modifier.width(6.dp))
        Box(
            Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(if (carrying) RedDot else GreyDot)
        )
        Spacer(Modifier.width(8.dp))
        Text(label, fontSize = 16.sp, color = TextSecondary, modifier = Modifier.weight(1f))
        Box {
            OutlinedButton(onClick = { open = true }) {
                Text(shown, fontSize = 16.sp, color = TextPrimary)
            }
            DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                DropdownMenuItem(
                    text = { Text("تلقائي", fontSize = 16.sp) },
                    onClick = {
                        open = false
                        onPick("auto")
                    }
                )
                options.forEach { (guid, name) ->
                    DropdownMenuItem(
                        text = { Text(name, fontSize = 16.sp) },
                        onClick = {
                            open = false
                            onPick(guid)
                        }
                    )
                }
            }
        }
    }
}
