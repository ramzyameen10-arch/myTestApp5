package com.v2ray.ang.ui.mobile.main.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.v2ray.ang.R
import com.v2ray.ang.ui.mobile.main.MainAction
import com.v2ray.ang.vm.MainViewModel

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
    val serversFlow = remember(uiState.selectedGroupId) {
        mainViewModel.serversForGroup(uiState.selectedGroupId)
    }
    val servers by serversFlow.collectAsStateWithLifecycle()
    val selected = servers.firstOrNull { it.guid == uiState.selectedGuid }
    var menuOpen by remember { mutableStateOf(false) }

    val running = uiState.isRunning
    val accent = if (running) Color(0xFF2E7D32) else Color(0xFF546E7A)
    val canToggle = running || selected != null

    // بعد الاتصال يُقاس البنج تلقائياً، كما في الواجهة الأصلية.
    LaunchedEffect(running) {
        if (running) onAction(MainAction.TestCurrentServer)
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Column(
            modifier = Modifier.fillMaxSize().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // الشريط العلوي: الاسم، تحديث، إضافة، الواجهة الأصلية
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "اتصالي",
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { onAction(MainAction.UpdateSubscriptions) }) {
                    Text("↻", style = MaterialTheme.typography.titleLarge)
                }
                IconButton(onClick = onOpenClassic) {
                    Text("＋", style = MaterialTheme.typography.titleLarge)
                }
                IconButton(onClick = onOpenClassic) {
                    Icon(painterResource(R.drawable.ic_settings_24dp), contentDescription = "الواجهة الرئيسية")
                }
            }

            Spacer(Modifier.height(12.dp))

            // اختيار التكوين في أعلى الصفحة
            Box(Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { menuOpen = true },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = servers.isNotEmpty()
                ) {
                    Text(
                        text = selected?.profile?.remarks
                            ?: if (servers.isEmpty()) "لا توجد تكوينات" else "اختر تكويناً"
                    )
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    servers.forEach { item ->
                        DropdownMenuItem(
                            text = { Text(item.profile.remarks) },
                            onClick = {
                                menuOpen = false
                                onAction(MainAction.SelectServer(item.guid))
                            }
                        )
                    }
                }
            }

            Spacer(Modifier.weight(1f))

            Box(
                modifier = Modifier
                    .size(180.dp)
                    .clip(CircleShape)
                    .background(accent)
                    .clickable(enabled = canToggle) { onAction(MainAction.ToggleService) },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(if (running) R.drawable.ic_stop_24dp else R.drawable.ic_play_24dp),
                    contentDescription = if (running) "قطع الاتصال" else "اتصال",
                    tint = Color.White,
                    modifier = Modifier.size(64.dp)
                )
            }

            Spacer(Modifier.height(16.dp))

            Text(
                text = if (running) "متصل" else "غير متصل",
                style = MaterialTheme.typography.titleMedium,
                color = accent
            )

            if (running) {
                val delay = selected?.testDelayMillis ?: 0L
                val pingText = when {
                    uiState.isTesting -> "جارٍ قياس البنج..."
                    delay > 0L -> "البنج: $delay ms"
                    delay < 0L -> "فشل قياس البنج"
                    else -> ""
                }
                if (pingText.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Text(text = pingText, style = MaterialTheme.typography.bodyLarge)
                }
            }

            Spacer(Modifier.weight(1f))
        }
    }
}
