package com.idealhome.app.ui.pages

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.idealhome.app.ui.components.LineIcons
import com.idealhome.app.ui.components.Segmented
import com.idealhome.app.ui.theme.Blue
import com.idealhome.app.ui.theme.Green
import com.idealhome.app.ui.theme.Teal
import com.idealhome.app.vm.AppViewModel
import com.idealhome.app.vm.AppViewModel.SyncStatus
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** AI 设置页：本地/云端双模式 + 云端配置 + 讯飞开关 */
@Composable
fun AiSettingsScreen(vm: AppViewModel, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val aiMode by vm.prefs.aiMode.collectAsStateWithLifecycle(initialValue = "local")
    val cloud by vm.prefs.cloudConfig.collectAsStateWithLifecycle(initialValue = com.idealhome.app.data.AiCloudConfig())
    val xfOn by vm.prefs.xfOn.collectAsStateWithLifecycle(initialValue = true)

    var modeIdx by remember(aiMode) { mutableStateOf(if (aiMode == "cloud") 1 else 0) }
    var url by remember(cloud.baseUrl) { mutableStateOf(cloud.baseUrl) }
    var model by remember(cloud.model) { mutableStateOf(cloud.model) }
    var key by remember(cloud.apiKey) { mutableStateOf(cloud.apiKey) }

    SubShell("AI 设置", onBack) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp)) {
            Spacer(Modifier.height(10.dp))
            Text("引擎模式", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            Segmented(listOf("本地（离线）", "云端 API"), modeIdx, onSelect = { i ->
                modeIdx = i
                scope.launch { vm.prefs.setAiMode(if (i == 1) "cloud" else "local") }
            })
            Spacer(Modifier.height(8.dp))
            Text(if (modeIdx == 0) "本地规则引擎：离线可用、零费用，支持记账/待办/计时/备忘等常见指令"
            else "云端模型：理解更强，数据发往你配置的端点", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)

            if (modeIdx == 1) {
                Spacer(Modifier.height(18.dp))
                Text("Base URL", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                TextFieldBox(url) { url = it }
                Spacer(Modifier.height(10.dp))
                Text("模型", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                TextFieldBox(model) { model = it }
                Spacer(Modifier.height(10.dp))
                Text("API Key", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                TextFieldBox(key) { key = it }
                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = {
                        scope.launch { vm.prefs.setCloud(url.trim(), model.trim(), key.trim()) }
                        Toast.makeText(ctx, "云端配置已保存", Toast.LENGTH_SHORT).show()
                    },
                    shape = RoundedCornerShape(12.dp), colors = ButtonDefaults.buttonColors(containerColor = Blue)
                ) { Text("保存云端配置") }
            }

            Spacer(Modifier.height(22.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("讯飞语音听写", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Text("AI 面板麦克风使用讯飞识别", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = xfOn, onCheckedChange = { scope.launch { vm.prefs.setXfOn(it) } })
            }
            Spacer(Modifier.height(30.dp))
        }
    }
}

    /** 账号与云同步页 */
    @Composable
    fun WebDavScreen(vm: AppViewModel, onBack: () -> Unit) {
        val ctx = LocalContext.current
        val scope = rememberCoroutineScope()
        val cfg by vm.prefs.webDav.collectAsStateWithLifecycle(initialValue = com.idealhome.app.data.WebDavConfig())
        val autoSync by vm.prefs.autoSync.collectAsStateWithLifecycle(initialValue = true)
        val lastSyncAt by vm.prefs.lastSyncAt.collectAsStateWithLifecycle(initialValue = 0L)
        val sync by vm.syncState.collectAsStateWithLifecycle(initialValue = AppViewModel.SyncState())

        var url by remember(cfg.url) { mutableStateOf(cfg.url) }
        var user by remember(cfg.user) { mutableStateOf(cfg.user) }
        var pass by remember(cfg.password) { mutableStateOf(cfg.password) }

        fun toast(m: String) = Toast.makeText(ctx, m, Toast.LENGTH_SHORT).show()
        fun hostOf(u: String): String = runCatching { java.net.URI(u).host }.getOrDefault(u)
        fun fmtSyncTime(ts: Long): String = SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(Date(ts))

        SubShell("账号与云同步", onBack) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp)) {
                Spacer(Modifier.height(10.dp))
                Text("登录 WebDAV（坚果云等）即开启云同步：数据自动在设备间跟随", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(14.dp))

                // 已登录账号卡
                if (cfg.url.isNotBlank()) {
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                            .background(Blue.copy(alpha = 0.08f)).padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("●", fontSize = 14.sp, color = Green)
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text("已登录账号", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${cfg.user}@${hostOf(cfg.url)}", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }

                Text("服务器地址", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                TextFieldBox(url) { url = it }
                Spacer(Modifier.height(10.dp))
                Text("账号", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                TextFieldBox(user) { user = it }
                Spacer(Modifier.height(10.dp))
                Text("应用密码", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                TextFieldBox(pass) { pass = it }
                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = {
                        scope.launch { vm.prefs.setWebDav(url.trim(), user.trim(), pass.trim()) }
                        toast("配置已保存")
                        vm.syncNow { toast(it) }
                    },
                    shape = RoundedCornerShape(12.dp), colors = ButtonDefaults.buttonColors(containerColor = Blue)
                ) { Text("保存并登录") }

                Spacer(Modifier.height(18.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("自动同步", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Text("进前台拉取、退后台备份", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = autoSync, onCheckedChange = { scope.launch { vm.prefs.setAutoSync(it) } })
                }
                Spacer(Modifier.height(10.dp))
                val statusText = when (sync.status) {
                    SyncStatus.SYNCING -> "同步中…"
                    SyncStatus.SUCCESS -> "已同步" + if (sync.lastSyncAt > 0) " · " + fmtSyncTime(sync.lastSyncAt) else ""
                    SyncStatus.FAILED -> "同步失败：${sync.message}"
                    else -> if (lastSyncAt > 0) "上次同步：" + fmtSyncTime(lastSyncAt) else "尚未同步"
                }
                Text(
                    statusText, fontSize = 12.sp,
                    color = when (sync.status) {
                        SyncStatus.FAILED -> MaterialTheme.colorScheme.error
                        SyncStatus.SYNCING -> Blue
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = { vm.syncNow { toast(it) } },
                    shape = RoundedCornerShape(12.dp), colors = ButtonDefaults.buttonColors(containerColor = Teal)
                ) { Text("立即同步") }

                Spacer(Modifier.height(22.dp))
                Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            if (cfg.url.isBlank()) toast("请先保存 WebDAV 配置")
                            else vm.backupToWebDav(cfg) { toast(it) }
                        },
                        shape = RoundedCornerShape(12.dp), colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) { Text("仅备份", color = MaterialTheme.colorScheme.onSurface) }
                    Button(
                        onClick = {
                            if (cfg.url.isBlank()) toast("请先保存 WebDAV 配置")
                            else vm.restoreFromWebDav(cfg) { toast(it) }
                        },
                        shape = RoundedCornerShape(12.dp), colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) { Text("仅恢复", color = MaterialTheme.colorScheme.onSurface) }
                }
                Spacer(Modifier.height(16.dp))
                Text("说明：同步走 WebDAV 全量 JSON，仅增不删——多设备离线各写、联网后互相合并，不会丢数据；删除不跨设备传播。数据存于你自己的网盘，不经任何第三方。", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        val json = vm.exportJson()
                        val file = java.io.File(ctx.getExternalFilesDir(null), "idealhome_export.json")
                        file.writeText(json)
                        toast("已导出到 ${file.absolutePath}")
                    },
                    shape = RoundedCornerShape(12.dp), colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) { Text("导出 JSON 到本地", color = MaterialTheme.colorScheme.onSurface) }
                Spacer(Modifier.height(30.dp))
            }
        }
    }

@Composable
private fun TextFieldBox(value: String, onChange: (String) -> Unit) {
    BasicTextField(
        value = value, onValueChange = onChange,
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        textStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 13.5.sp)
    )
}
