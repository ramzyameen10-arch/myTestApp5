package com.v2ray.ang.ui.mobile.main.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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

private val DarkBg = Color(0xFF0E1116)
private val TextPrimary = Color(0xFFFFFFFF)
private val TextSecondary = Color(0xFFB0BEC5)
private val TextHint = Color(0xFF78909C)
private val BoxBorder = Color(0xFF90A4AE)
private val AutoButton = Color(0xFF1E88E5)
private val PanelBg = Color(0xFF161B22)

/**
 * واجهة "اتصالي" الرئيسية. واجهة عرض تعتمد على الـ ViewModel نفسه،
 * فكل تفاعل فيها ينفّذ الإجراء نفسه في الواجهة الأصلية.
 */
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
    val modeOptions = servers.map { it.guid to it.profile.remarks }

    var menuOpen by remember { mutableStateOf(false) }
    var refreshing by remember { mutableStateOf(false) }
    var refreshMessage by remember { mutableStateOf("") }
    var autoPending by remember { mutableStateOf(false) }
    var sawTesting by remember { mutableStateOf(false) }
    var pendingConnect by remember { mutableStateOf(false) }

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

    // اختيار تلقائي للتكوين: بعد انتهاء اختبار الكل، يُختار الأسرع ويُتصل به مباشرة.
    LaunchedEffect(testing) {
        if (autoPending) {
            if (testing) {
                sawTesting = true
            } else if (sawTesting) {
                autoPending = false
                sawTesting = false
                val best = servers.filter { it.testDelayMillis > 0L }.minByOrNull { it.testDelayMillis }
                if (best == null) {
                    refreshMessage = "لا يوجد تكوين ناجح في الاختبار"
                } else {
                    refreshMessage = "تم اختيار التكوين الأسرع تلقائياً"
                    onAction(MainAction.SelectServer(best.guid))
                    if (running) pendingConnect = true
                    onAction(MainAction.ToggleService)
                }
            }
        }
    }
    // إذا كان متصلاً بتكوين آخر: يتوقف أولاً ثم يتصل بالأسرع.
    LaunchedEffect(running, pendingConnect) {
        if (pendingConnect && !running) {
            pendingConnect = false
            onAction(MainAction.ToggleService)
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
                .padding(start = 20.dp, end = 20.dp, top = 56.dp, bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // الشريط العلوي: تحديث، الواجهة الأصلية
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.weight(1f))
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
                    modifier = Modifier.size(52.dp)
                ) {
                    Text("↻", fontSize = 30.sp, color = TextPrimary)
                }
                IconButton(onClick = onOpenClassic, modifier = Modifier.size(52.dp)) {
                    Icon(
                        painter = painterResource(R.drawable.ic_settings_24dp),
                        contentDescription = "الواجهة الرئيسية",
                        tint = TextPrimary,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }

            if (refreshMessage.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Text(text = refreshMessage, fontSize = 17.sp, color = TextSecondary)
            }

            Spacer(Modifier.height(10.dp))

            // حاوية واحدة: اختر تكوين، حقل التكوينات، اختيار تلقائي، التبديل، وأوضاع الشبكة
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(PanelBg)
                    .padding(16.dp)
            ) {
                Text(
                    text = "اختر تكوين",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))

                Box(Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { menuOpen = true },
                        modifier = Modifier.fillMaxWidth().height(64.dp),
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
                                }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                // اختيار تلقائي للتكوين: زر بارز بلون مختلف، على الجهة اليسرى
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    Button(
                        onClick = {
                            if (!testing) {
                                autoPending = true
                                sawTesting = false
                                onAction(MainAction.TestRealAllServers)
                            }
                        },
                        enabled = !testing && servers.isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AutoButton,
                            contentColor = Color.White,
                            disabledContainerColor = Color(0xFF37474F),
                            disabledContentColor = TextHint
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("اختيار تلقائي للتكوين", fontSize = 17.sp, fontWeight = FontWeight.Bold)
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

                // أوضاع الشبكة: تلقائي أو تكوين ثابت لكل نوع شبكة
                NetworkModeRow("شبكة الواي فاي", wifiMode, modeOptions) {
                    mainViewModel.setNetworkMode(1, it)
                }
                Spacer(Modifier.height(8.dp))
                NetworkModeRow("البيانات", cellMode, modeOptions) {
                    mainViewModel.setNetworkMode(2, it)
                }
            }

            Spacer(Modifier.height(16.dp))

            // نتيجة الاختبار تحت الحالة (مستقلة عن الرسائل العامة)
            Text(
                text = if (running) "متصل" else "غير متصل",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = if (running) Color(0xFF81C784) else TextSecondary
            )

            Spacer(Modifier.height(8.dp))

            OutlinedButton(
                onClick = { onAction(MainAction.TestCurrentServer) },
                enabled = running && !testing
            ) {
                Text("اختبار الاتصال", fontSize = 18.sp, color = TextPrimary)
            }

            Spacer(Modifier.height(8.dp))

            val pingText = when {
                testing -> "جاري اختبار سرعة الاتصال..."
                running && (lastTest?.delayMillis ?: 0L) > 0L -> "البنج: ${lastTest?.delayMillis} ms"
                running && lastTest?.errorMessage?.isNotEmpty() == true -> "فشل اختبار الاتصال"
                else -> ""
            }
            if (pingText.isNotEmpty()) {
                Text(text = pingText, fontSize = 20.sp, fontWeight = FontWeight.Medium, color = TextPrimary)
            }

            Spacer(Modifier.weight(1f))

            // الرسائل العامة في مربع منفصل
            notice?.let {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(PanelBg)
                        .padding(12.dp)
                ) {
                    Text(text = it, fontSize = 16.sp, color = TextSecondary)
                }
                Spacer(Modifier.height(12.dp))
            }

            // زر الاتصال في أسفل الشاشة، بحجم أصغر
            Box(
                modifier = Modifier
                    .size(110.dp)
                    .clip(CircleShape)
                    .background(accent)
                    .clickable(enabled = canToggle) { onAction(MainAction.ToggleService) },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(if (running) R.drawable.ic_stop_24dp else R.drawable.ic_play_24dp),
                    contentDescription = if (running) "قطع الاتصال" else "اتصال",
                    tint = Color.White,
                    modifier = Modifier.size(48.dp)
                )
            }
        }
    }
}

/** صف اختيار وضع نوع الشبكة: تلقائي أو تكوين ثابت من القائمة. */
@Composable
private fun NetworkModeRow(
    label: String,
    value: String,
    options: List<Pair<String, String>>,
    onPick: (String) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    val shown = if (value == "auto") "تلقائي" else options.firstOrNull { it.first == value }?.second ?: "تلقائي"
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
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
