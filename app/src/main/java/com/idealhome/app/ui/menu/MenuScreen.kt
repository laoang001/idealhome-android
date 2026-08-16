package com.idealhome.app.ui.menu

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.idealhome.app.ui.add.AddKind
import com.idealhome.app.ui.components.LineIcons
import com.idealhome.app.ui.components.TopGear
import com.idealhome.app.ui.menu.MenuScreen
import com.idealhome.app.ui.pages.SubPage
import com.idealhome.app.ui.theme.Amber
import com.idealhome.app.ui.theme.AmberBg
import com.idealhome.app.ui.theme.Blue
import com.idealhome.app.ui.theme.BlueBg
import com.idealhome.app.ui.theme.Green
import com.idealhome.app.ui.theme.GreenBg
import com.idealhome.app.ui.theme.Indigo
import com.idealhome.app.ui.theme.IndigoBg
import com.idealhome.app.ui.theme.Pink
import com.idealhome.app.ui.theme.PinkBg
import com.idealhome.app.ui.theme.Red
import com.idealhome.app.ui.theme.RedBg
import com.idealhome.app.ui.theme.Teal
import com.idealhome.app.ui.theme.TealBg

/** 底栏"菜单"主 Tab：全部功能入口列表（与今天/日历同级，底部栏保留） */
@Composable
fun MenuScreen(
    onSettings: () -> Unit,
    onNavigate: (SubPage, Long?) -> Unit,
    onAdd: (AddKind) -> Unit
) {
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(horizontal = 18.dp)) {
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("全部功能", fontSize = 27.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onBackground)
                Text(com.idealhome.app.ui.components.APP_VERSION, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            TopGear(onClick = onSettings)
        }
        Spacer(Modifier.height(12.dp))
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 112.dp)) {
            DrawerItem(LineIcons.Wallet, Red, RedBg, "记账", "收入 / 支出 / 转账") { onAdd(AddKind.EXPENSE) }
            DrawerItem(LineIcons.List, Blue, BlueBg, "记物", "资产登记 · 总价/日均") { onNavigate(SubPage.ASSETS_HOME, null) }
            DrawerItem(LineIcons.Check, Amber, AmberBg, "待办", "清单 / 待办事项") { onAdd(AddKind.TASK) }
            DrawerItem(LineIcons.Star, Teal, TealBg, "习惯打卡", "每日习惯与连续天数") { onNavigate(SubPage.HABITS, null) }
            DrawerItem(LineIcons.Star, Indigo, IndigoBg, "目标追踪", "进度与里程碑") { onNavigate(SubPage.GOALS, null) }
            DrawerItem(LineIcons.Timer, Pink, PinkBg, "倒数日", "重要日期提醒") { onNavigate(SubPage.COUNTDOWNS, null) }
            DrawerItem(LineIcons.Gear, Indigo, IndigoBg, "设置", "主题 / 同步 / AI / 模块设置") { onNavigate(SubPage.SETTINGS, null) }
            Spacer(Modifier.height(16.dp))
        }
    }
}

/**
 * 右侧抽屉内容：参考图2 的"全部功能"大列表
 * 入口点击 → 关闭抽屉 → 跳到对应页面或弹出对应录入表单
 */
@Composable
fun DrawerContent(
    isDark: Boolean,
    onToggleTheme: () -> Unit,
    onClose: () -> Unit,
    onNavigate: (SubPage, Long?) -> Unit = { _, _ -> },
    onAdd: (AddKind) -> Unit = {},
    onAiOpen: () -> Unit = {}
) {
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        // 顶栏：大标题 + 关闭
        Row(
            Modifier.fillMaxWidth().padding(start = 20.dp, top = 14.dp, end = 8.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("全部功能", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurface)
                Text(com.idealhome.app.ui.components.APP_VERSION, fontSize = 10.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.weight(1f))
            IconButton(onClick = onClose) {
                Icon(LineIcons.Close, "关闭", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.height(8.dp))
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 4.dp)) {
            DrawerItem(LineIcons.Wallet, Red, RedBg, "记账", "收入 / 支出 / 转账") {
                onClose(); onAdd(AddKind.EXPENSE)
            }
            DrawerItem(LineIcons.List, Blue, BlueBg, "记物", "资产登记 · 总价/日均") {
                onClose(); onNavigate(SubPage.ASSETS_HOME, null)
            }
            DrawerItem(LineIcons.Check, Amber, AmberBg, "待办", "清单 / 待办事项") {
                onClose(); onAdd(AddKind.TASK)
            }
            DrawerItem(LineIcons.Star, Teal, TealBg, "习惯打卡", "每日习惯与连续天数") {
                onClose(); onNavigate(SubPage.HABITS, null)
            }
            DrawerItem(LineIcons.Star, Indigo, IndigoBg, "目标追踪", "进度与里程碑") {
                onClose(); onNavigate(SubPage.GOALS, null)
            }
            DrawerItem(LineIcons.Timer, Pink, PinkBg, "倒数日", "重要日期提醒") {
                onClose(); onNavigate(SubPage.COUNTDOWNS, null)
            }
            DrawerItem(LineIcons.Gear, Indigo, IndigoBg, "设置", "主题 / 同步 / AI / 模块设置") {
                onClose(); onNavigate(SubPage.SETTINGS, null)
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun DrawerItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    bg: Color,
    title: String,
    sub: String,
    onClick: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 5.dp)
            .clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.background)
            .clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(tint),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = Color.White, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            Text(sub, fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
