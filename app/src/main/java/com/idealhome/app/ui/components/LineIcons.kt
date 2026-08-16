package com.idealhome.app.ui.components

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * v4 定稿线性 SVG 风格图标（stroke 风格，Icon() 统一 tint）
 * 全部用 PathBuilder 稳定成员方法（moveTo/lineTo/quadTo/arcTo/curveTo/close）手画
 */
object LineIcons {

    private fun PathBuilder.roundRect(x: Float, y: Float, w: Float, h: Float, r: Float) {
        moveTo(x + r, y)
        lineTo(x + w - r, y)
        quadTo(x + w, y, x + w, y + r)
        lineTo(x + w, y + h - r)
        quadTo(x + w, y + h, x + w - r, y + h)
        lineTo(x + r, y + h)
        quadTo(x, y + h, x, y + h - r)
        lineTo(x, y + r)
        quadTo(x, y, x + r, y)
        close()
    }

    private fun PathBuilder.circle(cx: Float, cy: Float, r: Float) {
        val k = r * 0.5523f
        moveTo(cx - r, cy)
        curveTo(cx - r, cy - k, cx - k, cy - r, cx, cy - r)
        curveTo(cx + k, cy - r, cx + r, cy - k, cx + r, cy)
        curveTo(cx + r, cy + k, cx + k, cy + r, cx, cy + r)
        curveTo(cx - k, cy + r, cx - r, cy + k, cx - r, cy)
        close()
    }

    private fun stroke(name: String, block: (PathBuilder) -> Unit): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) { block(this) }
        }.build()

    /** 今天：日历+横线 */
    val Today: ImageVector by lazy { stroke("Today") { pb ->
        pb.roundRect(3f, 5f, 18f, 16f, 3f)
        pb.moveTo(3f, 10f); pb.lineTo(21f, 10f)
        pb.moveTo(8f, 2f); pb.lineTo(8f, 6f)
        pb.moveTo(16f, 2f); pb.lineTo(16f, 6f)
    } }

    /** 日历 */
    val Calendar: ImageVector by lazy { stroke("Calendar") { pb ->
        pb.roundRect(3f, 4f, 18f, 17f, 3f)
        pb.moveTo(3f, 9f); pb.lineTo(21f, 9f)
        pb.moveTo(8f, 2f); pb.lineTo(8f, 5f)
        pb.moveTo(16f, 2f); pb.lineTo(16f, 5f)
    } }

    /** AI：四角星（填充） */
    val Star: ImageVector by lazy {
        ImageVector.Builder("Star", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 2f); lineTo(14.6f, 8.9f); lineTo(21.5f, 11.5f)
                lineTo(14.6f, 14.1f); lineTo(12f, 21f); lineTo(9.4f, 14.1f)
                lineTo(2.5f, 11.5f); lineTo(9.4f, 8.9f); close()
            }
        }.build()
    }

    /** 统计：柱状 */
    val Chart: ImageVector by lazy { stroke("Chart") { pb ->
        pb.moveTo(6f, 20f); pb.lineTo(6f, 10f)
        pb.moveTo(12f, 20f); pb.lineTo(12f, 4f)
        pb.moveTo(18f, 20f); pb.lineTo(18f, 14f)
    } }

    /** 菜单：三横线 */
    val Menu: ImageVector by lazy { stroke("Menu") { pb ->
        pb.moveTo(4f, 6f); pb.lineTo(20f, 6f)
        pb.moveTo(4f, 12f); pb.lineTo(20f, 12f)
        pb.moveTo(4f, 18f); pb.lineTo(20f, 18f)
    } }

    /** 麦克风 */
    val Mic: ImageVector by lazy { stroke("Mic") { pb ->
        pb.roundRect(9f, 3f, 6f, 11f, 3f)
        pb.moveTo(12f, 17f); pb.lineTo(12f, 20f)
        pb.moveTo(5f, 11f)
        pb.curveTo(5f, 15.8f, 8.2f, 19f, 12f, 19f)
        pb.curveTo(15.8f, 19f, 19f, 15.8f, 19f, 11f)
    } }

    /** 加号 */
    val Add: ImageVector by lazy { stroke("Add") { pb ->
        pb.moveTo(12f, 5f); pb.lineTo(12f, 19f)
        pb.moveTo(5f, 12f); pb.lineTo(19f, 12f)
    } }

    /** 减号 */
    val Minus: ImageVector by lazy { stroke("Minus") { pb ->
        pb.moveTo(5f, 12f); pb.lineTo(19f, 12f)
    } }

    /** 左箭头（爱时间风格日期切换） */
    val ChevronLeft: ImageVector by lazy { stroke("ChevronLeft") { pb ->
        pb.moveTo(15f, 6f); pb.lineTo(9f, 12f); pb.lineTo(15f, 18f)
    } }

    /** 右箭头（爱时间风格日期切换） */
    val ChevronRight: ImageVector by lazy { stroke("ChevronRight") { pb ->
        pb.moveTo(9f, 6f); pb.lineTo(15f, 12f); pb.lineTo(9f, 18f)
    } }

    /** 对勾 */
    val Check: ImageVector by lazy { stroke("Check") { pb ->
        pb.moveTo(5f, 12f); pb.lineTo(10f, 17f); pb.lineTo(19f, 6f)
    } }

    /** 计时器 */
    val Timer: ImageVector by lazy { stroke("Timer") { pb ->
        pb.circle(12f, 14f, 9f)
        pb.moveTo(12f, 12f); pb.lineTo(12f, 8f)
        pb.moveTo(12f, 12f); pb.lineTo(15.5f, 14.5f)
    } }

    /** 关闭 */
    val Close: ImageVector by lazy { stroke("Close") { pb ->
        pb.moveTo(6f, 6f); pb.lineTo(18f, 18f)
        pb.moveTo(18f, 6f); pb.lineTo(6f, 18f)
    } }

    /** 齿轮（设置） */
    val Gear: ImageVector by lazy { stroke("Gear") { pb ->
        pb.circle(12f, 12f, 9f)
        pb.circle(12f, 12f, 3f)
        pb.moveTo(12f, 3f); pb.lineTo(12f, 6f)
        pb.moveTo(21f, 12f); pb.lineTo(18f, 12f)
        pb.moveTo(3f, 12f); pb.lineTo(6f, 12f)
    } }

    /** 云（WebDAV） */
    val Cloud: ImageVector by lazy { stroke("Cloud") { pb ->
        pb.moveTo(7f, 18f)
        pb.curveTo(3.5f, 18f, 2f, 15.5f, 2f, 13f)
        pb.curveTo(2f, 10.5f, 4f, 8.5f, 6.5f, 8.5f)
        pb.curveTo(6.5f, 5f, 9f, 3f, 12.5f, 3f)
        pb.curveTo(16f, 3f, 18.5f, 5.5f, 18.5f, 9f)
        pb.curveTo(21f, 9f, 22f, 11f, 22f, 13.5f)
        pb.curveTo(22f, 16f, 20f, 18f, 17f, 18f)
        pb.close()
    } }

    /** 待办/清单 */
    val List: ImageVector by lazy { stroke("List") { pb ->
        pb.moveTo(8f, 6f); pb.lineTo(20f, 6f)
        pb.moveTo(8f, 12f); pb.lineTo(20f, 12f)
        pb.moveTo(8f, 18f); pb.lineTo(20f, 18f)
        pb.moveTo(3.5f, 6f); pb.lineTo(4.5f, 6f)
        pb.moveTo(3.5f, 12f); pb.lineTo(4.5f, 12f)
        pb.moveTo(3.5f, 18f); pb.lineTo(4.5f, 18f)
    } }

    /** 铅笔（录入） */
    val Edit: ImageVector by lazy { stroke("Edit") { pb ->
        pb.moveTo(4f, 20f); pb.lineTo(8f, 19f); pb.lineTo(19f, 8f)
        pb.curveTo(19.8f, 7.2f, 19.8f, 6f, 19f, 5.2f)
        pb.lineTo(18.8f, 5f)
        pb.curveTo(18f, 4.2f, 16.8f, 4.2f, 16f, 5f)
        pb.lineTo(5f, 16f)
        pb.close()
    } }

    /** 钱包（记账） */
    val Wallet: ImageVector by lazy { stroke("Wallet") { pb ->
        pb.roundRect(3f, 5f, 18f, 14f, 4f)
        pb.moveTo(3f, 9f); pb.lineTo(21f, 9f)
        pb.moveTo(15f, 15f); pb.lineTo(16f, 15f)
    } }

    /** 垃圾桶（删除） */
    val Trash: ImageVector by lazy { stroke("Trash") { pb ->
        pb.moveTo(4f, 7f); pb.lineTo(20f, 7f)
        pb.moveTo(9f, 7f); pb.lineTo(9f, 4f); pb.lineTo(15f, 4f); pb.lineTo(15f, 7f)
        pb.moveTo(6f, 7f); pb.lineTo(7.5f, 20f); pb.lineTo(16.5f, 20f); pb.lineTo(18f, 7f)
        pb.moveTo(10f, 11f); pb.lineTo(10f, 16f)
        pb.moveTo(14f, 11f); pb.lineTo(14f, 16f)
    } }

    /** 返回箭头（左箭头） */
    val Arrow: ImageVector by lazy { stroke("Arrow") { pb ->
        pb.moveTo(20f, 12f); pb.lineTo(4f, 12f)
        pb.moveTo(10f, 6f); pb.lineTo(4f, 12f); pb.lineTo(10f, 18f)
    } }

    /** 刷新（循环箭头） */
    val Refresh: ImageVector by lazy { stroke("Refresh") { pb ->
        pb.moveTo(4f, 4f); pb.lineTo(4f, 9f); pb.lineTo(9f, 9f)
        pb.moveTo(20f, 4f); pb.lineTo(20f, 9f); pb.lineTo(15f, 9f)
        pb.moveTo(4f, 9f)
        pb.curveTo(5.5f, 6f, 8.5f, 4f, 12f, 4f)
        pb.curveTo(15.5f, 4f, 18.5f, 6f, 20f, 9f)
        pb.moveTo(4f, 15f)
        pb.curveTo(5.5f, 18f, 8.5f, 20f, 12f, 20f)
        pb.curveTo(15.5f, 20f, 18.5f, 18f, 20f, 15f)
    } }

    /** 分享（三个点连线） */
    val Share: ImageVector by lazy { stroke("Share") { pb ->
        pb.circle(6f, 12f, 2.5f)
        pb.circle(18f, 6f, 2.5f)
        pb.circle(18f, 18f, 2.5f)
        pb.moveTo(8f, 11f); pb.lineTo(16f, 7f)
        pb.moveTo(8f, 13f); pb.lineTo(16f, 17f)
    } }

    /** 标签 */
    val Tag: ImageVector by lazy { stroke("Tag") { pb ->
        pb.moveTo(3f, 12f); pb.lineTo(11f, 4f); pb.lineTo(20f, 4f); pb.lineTo(20f, 13f); pb.lineTo(12f, 21f); pb.close()
        pb.moveTo(7f, 9f); pb.lineTo(8f, 10f)
    } }

    /** 定位针 */
    val Pin: ImageVector by lazy { stroke("Pin") { pb ->
        pb.moveTo(12f, 22f); pb.lineTo(12f, 14f)
        pb.circle(12f, 9f, 6f)
        pb.moveTo(12f, 9f); pb.lineTo(12f, 14f)
    } }

    /** 相机 */
    val Camera: ImageVector by lazy { stroke("Camera") { pb ->
        pb.roundRect(3f, 7f, 18f, 13f, 2f)
        pb.moveTo(8f, 7f); pb.lineTo(9.5f, 4f); pb.lineTo(14.5f, 4f); pb.lineTo(16f, 7f)
        pb.circle(12f, 13.5f, 3.5f)
    } }

    /** 文件夹 */
    val Folder: ImageVector by lazy { stroke("Folder") { pb ->
        pb.moveTo(3f, 6f); pb.lineTo(10f, 6f); pb.lineTo(12f, 8f); pb.lineTo(21f, 8f); pb.lineTo(21f, 18f); pb.lineTo(3f, 18f); pb.close()
    } }

    /** 上传（向上箭头） */
    val Upload: ImageVector by lazy { stroke("Upload") { pb ->
        pb.moveTo(12f, 4f); pb.lineTo(12f, 16f)
        pb.moveTo(6f, 10f); pb.lineTo(12f, 4f); pb.lineTo(18f, 10f)
        pb.moveTo(4f, 20f); pb.lineTo(20f, 20f)
    } }

    /** 九宫格 */
    val Grid: ImageVector by lazy { stroke("Grid") { pb ->
        pb.roundRect(3f, 3f, 8f, 8f, 1.5f)
        pb.roundRect(13f, 3f, 8f, 8f, 1.5f)
        pb.roundRect(3f, 13f, 8f, 8f, 1.5f)
        pb.roundRect(13f, 13f, 8f, 8f, 1.5f)
    } }
}
