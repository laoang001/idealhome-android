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
import kotlinx.coroutines.launch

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

/** WebDAV 备份页 */
@Composable
fun WebDavScreen(vm: AppViewModel, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val cfg by vm.prefs.webDav.collectAsStateWithLifecycle(initialValue = com.idealhome.app.data.WebDavConfig())

    var url by remember(cfg.url) { mutableStateOf(cfg.url) }
    var user by remember(cfg.user) { mutableStateOf(cfg.user) }
    var pass by remember(cfg.password) { mutableStateOf(cfg.password) }

    fun toast(m: String) = Toast.makeText(ctx, m, Toast.LENGTH_SHORT).show()

    SubShell("WebDAV 备份", onBack) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp)) {
            Spacer(Modifier.height(10.dp))
            Text("支持坚果云等任意 WebDAV 服务", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(14.dp))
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
                onClick = { scope.launch { vm.prefs.setWebDav(url.trim(), user.trim(), pass.trim()) }; toast("配置已保存") },
                shape = RoundedCornerShape(12.dp), colors = ButtonDefaults.buttonColors(containerColor = Blue)
            ) { Text("保存配置") }

            Spacer(Modifier.height(22.dp))
            Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        if (cfg.url.isBlank()) { toast("请先保存 WebDAV 配置"); return@Button }
                        vm.backupToWebDav(cfg) { toast(it) }
                    },
                    shape = RoundedCornerShape(12.dp), colors = ButtonDefaults.buttonColors(containerColor = Teal)
                ) { Text("备份到云端") }
                Button(
                    onClick = {
                        if (cfg.url.isBlank()) { toast("请先保存 WebDAV 配置"); return@Button }
                        vm.restoreFromWebDav(cfg) { toast(it) }
                    },
                    shape = RoundedCornerShape(12.dp), colors = ButtonDefaults.buttonColors(containerColor = Green)
                ) { Text("从云端恢复") }
            }
            Spacer(Modifier.height(16.dp))
            Text("备份内容：SQLite 数据库 + JSON 导出；恢复走 JSON 导入（安全，不覆盖本地结构）", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
