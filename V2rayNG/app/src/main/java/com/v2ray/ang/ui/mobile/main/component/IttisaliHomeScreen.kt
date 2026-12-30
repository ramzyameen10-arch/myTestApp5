package com.v2ray.ang.ui.mobile.main.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
    var menuOpen by remember { mutableStateOf(false) }
    var autoPending by remember { mutableStateOf(false) }
    var sawTesting by remember { mutableStateOf(false) }
    var pendingConnect by remember { mutableStateOf(false) }
    var refreshing by remember { mutableStateOf(false) }
    var refreshMessage by remember { mutableStateOf("") }

    val running = uiState.isRunning
    val autoSwitch by mainViewModel.autoSwitchEnabled.collectAsStateWithLifecycle()
    val notice by mainViewModel.autoSwitchNotice.collectAsStateWithLifecycle()
    val testing = uiState.isTesting
    val accent = if (running) Color(0xFF43A047) else Color(0xFF78909C)
    val canToggle = running || selected != null

    // نتيجة البنج تُقرأ من التخزين بعد انتهاء الاختبار، لتظهر مباشرة.
    // نتيجة القياس تأتي في الحالة نفسها التي تعرضها الواجهة الأصلية، وتبقى حتى الانفصال.
    var lastTest by remember { mutableStateOf<ConnectionTestResult?>(null) }
    val currentStatus = uiState.status
    LaunchedEffect(currentStatus) {
        if (currentStatus is MainStatus.ConnectionTest) lastTest = currentStatus.result
    }
    LaunchedEffect(running) {
        if (!running) lastTest = null
    }

    // اختيار تلقائي: بعد انتهاء اختبار الكل، يُختار الأسرع ويُتصل به مباشرة.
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

    // بعد ظهور حالة "متصل" يُجرى اختبار البنج تلقائياً.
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
            // الشريط العلوي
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
                Spacer(Modifier.height(10.dp))
                Text(text = refreshMessage, fontSize = 17.sp, color = TextSecondary)
            }

            Spacer(Modifier.height(16.dp))

            // اختيار التكوين في أعلى الصفحة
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
                    border = BorderStroke(2.dp, Color(0xFF90A4AE)),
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

            Spacer(Modifier.weight(1f))

            // زر الاتصال
            Box(
                modifier = Modifier
                    .size(150.dp)
                    .clip(CircleShape)
                    .background(accent)
                    .clickable(enabled = canToggle) { onAction(MainAction.ToggleService) },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(if (running) R.drawable.ic_stop_24dp else R.drawable.ic_play_24dp),
                    contentDescription = if (running) "قطع الاتصال" else "اتصال",
                    tint = Color.White,
                    modifier = Modifier.size(60.dp)
                )
            }

            Spacer(Modifier.height(18.dp))

            // الحالة
            Text(
                text = if (running) "متصل" else "غير متصل",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = if (running) Color(0xFF81C784) else TextSecondary
            )

            Spacer(Modifier.height(12.dp))

            // زر اختبار البنج تحت الحالة
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(
                    onClick = { onAction(MainAction.TestCurrentServer) },
                    enabled = running && !testing
                ) {
                    Text("اختبار الاتصال", fontSize = 18.sp, color = TextPrimary)
                }
                OutlinedButton(
                    onClick = {
                        if (!testing) {
                            autoPending = true
                            sawTesting = false
                            onAction(MainAction.TestRealAllServers)
                        }
                    },
                    enabled = !testing && servers.isNotEmpty()
                ) {
                    Text("اختيار تلقائي", fontSize = 18.sp, color = TextPrimary)
                }
            }

            Spacer(Modifier.height(12.dp))

            // نتيجة الاختبار
            val pingText = when {
                testing -> "جاري اختبار سرعة الاتصال..."
                running && (lastTest?.delayMillis ?: 0L) > 0L -> "البنج: ${lastTest?.delayMillis} ms"
                running && lastTest?.errorMessage?.isNotEmpty() == true -> "فشل اختبار الاتصال"
                else -> ""
            }
            if (pingText.isNotEmpty()) {
                Text(text = pingText, fontSize = 20.sp, fontWeight = FontWeight.Medium, color = TextPrimary)
            }

            Spacer(Modifier.height(12.dp))

            // مفتاح التبديل التلقائي (مطفأ افتراضياً)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "تبديل تلقائي (واي فاي ↔ بيانات)",
                    fontSize = 17.sp,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = autoSwitch,
                    onCheckedChange = { mainViewModel.setAutoSwitchEnabled(it) }
                )
            }

            notice?.let {
                Spacer(Modifier.height(8.dp))
                Text(text = it, fontSize = 16.sp, color = TextSecondary)
            }

            Spacer(Modifier.weight(1f))
        }
    }
}
